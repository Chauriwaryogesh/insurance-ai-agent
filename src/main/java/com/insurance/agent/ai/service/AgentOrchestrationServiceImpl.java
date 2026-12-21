package com.insurance.agent.ai.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.part.ReasoningPart;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.ai.google.genai.common.GoogleGenAiThinkingLevel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.google.genai.gaos.models.interactions.ThinkingLevel.ThinkingLevelEnum;
import com.insurance.agent.ai.annotation.TrackAIResponseTime;
import com.insurance.agent.ai.dto.AgentRequest;
import com.insurance.agent.ai.dto.AgentStreamResponse;
import com.insurance.agent.ai.enums.EventType;
import com.insurance.agent.ai.redis.RedisChatMemory;
import com.insurance.agent.ai.routing.AiTokenAndValidationAdvisor;
import com.insurance.agent.ai.routing.IntentRouter;
import com.insurance.agent.mcp.enums.ToolDomain;
import com.insurance.agent.mcp.tools.ToolRegistery;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

@Slf4j
@RequiredArgsConstructor
@Service
public class AgentOrchestrationServiceImpl implements IAgentOrchestrationService {

	private final ChatClient chatClient;
	private final RedisChatMemory redisChatMemeory;
	private final IntentRouter intentRouter;
	private final ToolRegistery toolRegistry;
	private final AiTokenAndValidationAdvisor tokenAndValidationAdvisor;

	private final AiModelRouterService aiModelRouterService;

	@Value("${spring.ai.google.genai.chat.options.model}")
	private String aiModel;

	@Value("${spring.ai.google.genai.chat.options.temperature:0.7}")
	private Double temperature;

	@Value("${spring.ai.google.genai.chat.options.max-tokens:1024}")
	private Integer maxTokenOutput;

	@Override
	@TrackAIResponseTime
	public Flux<AgentStreamResponse> processAgenticRequest(AgentRequest request, String userCode, String token,
			String userLanguage, String sourceSystem) {

		if (request.getThinkingLevel() == null || request.getThinkingLevel().value() == null
				|| request.getThinkingLevel().value().isBlank()) {
			request.setThinkingLevel(ThinkingLevelEnum.LOW);
		}

		GoogleGenAiThinkingLevel thinkingLevel = resolveThinkingLevel(request.getThinkingLevel().value());

		final String sessionId = request.getSessionId() != null ? request.getSessionId() : UUID.randomUUID().toString();
		final String customerNumber = request.getCustomerNumber();
		final String userPrompt = request.getPrompt();
		final String language = (userLanguage != null && !userLanguage.isBlank()) ? userLanguage : "English";

		if (log.isInfoEnabled()) {
			log.info("   Start | session={} | customer={} | lang={} | source={}", sessionId, customerNumber, language,
					sourceSystem);
			log.info("User Prompt: {}", userPrompt);
		}

		// STEP 1: Fetch previous 5 turns (10 messages) from Redis BEFORE saving current
		// turn
		return Flux.defer(() -> {
			final Boolean newSession = redisChatMemeory.syncSessionOrReset(customerNumber, sessionId);

			List<Message> history = newSession ? List.of() : redisChatMemeory.getLastTurnsAsMessages(customerNumber);

			String lastUserMsg = newSession ? null : redisChatMemeory.getLastUserMessage(customerNumber);

			ToolDomain lastDomain = newSession ? null : redisChatMemeory.getLastDomain(customerNumber);

			String lastAssistantMsg = newSession ? null : redisChatMemeory.getLastAssistantMessage(customerNumber);

			Set<ToolDomain> detectedDomains = intentRouter.detectDomains(userPrompt, lastUserMsg, lastAssistantMsg,
					lastDomain);

//			ToolDomain toolDomain = detectedDomains.stream().filter(r -> r.equals(ToolDomain.GENERAL)).findFirst()
//					.orElse(null);

			boolean isGeneralOnly = detectedDomains.size() == 1 && detectedDomains.contains(ToolDomain.GENERAL);
			GoogleGenAiThinkingLevel effectiveThinking = isGeneralOnly ? GoogleGenAiThinkingLevel.MINIMAL: thinkingLevel;
			
			if (isGeneralOnly) {
				request.setThinkingLevel(ThinkingLevelEnum.MINIMAL);
				request.setIncludeThoughts(Boolean.FALSE);
			}

			// STEP 2: Detect Intent (3-layer funnel) & auto-fetch ONLY matching
			// AiAgentTools Set<ToolDomain> detectedDomains =
			// intentRouter.detectDomains(userPrompt, lastUserMsg, lastDomain);
			Object[] selectedTools = toolRegistry.getToolsFor(detectedDomains);

			// MCP tool call Register

			ToolCallback[] mcpTools = toolRegistry.getMcpCallbacksFor(detectedDomains);

			ToolDomain primaryDomain = detectedDomains.stream().findFirst().orElse(ToolDomain.GENERAL);

			log.info("   Detected | session={} | domains={} | localBeans={} | mcpTools={}", sessionId, detectedDomains,
					selectedTools.length,
					java.util.Arrays.stream(mcpTools).map(t -> t.getToolDefinition().name()).toList());

			if (log.isInfoEnabled()) {
				log.info("   Detected | session={} | domains={} | primaryDomain={} | exposedToolBeans={}", sessionId,
						detectedDomains, primaryDomain, selectedTools.length);
			}

			// STEP 3: Bind runtime context into the master system prompt loaded from
			// insurance-system-prompt.txt
			String customerContext = (customerNumber != null && !customerNumber.isBlank())
					? "Authenticated Customer Number: " + customerNumber + " (use this directly when calling tools)."
					: "Customer Number not provided; ask or use search tools if needed.";

			String clarifyHint = detectedDomains.contains(ToolDomain.CLARIFY)
					? "The user's request is ambiguous. Ask one brief clarifying question (e.g., KYC, Policy, or Payment status) without guessing."
					: "Proceed directly using only the available tools for this turn.";

			// STEP 4: Build ChatClient request using defaultSystem (from file) + dynamic
			// tools + advisors + history

			List<String> candidateModels = aiModelRouterService.getOrderedAvailableModels();
			StringBuilder responseAccumulator = new StringBuilder();
			AtomicInteger thoughtChunkCount = new AtomicInteger();

			Flux<AgentStreamResponse> aiStream = this.streamWithModelFallback(candidateModels, 0, sessionId,
					(model, hasEmittedContent) -> {
						log.info("   Using AI model={} for session={}", model, sessionId);

						responseAccumulator.setLength(0);

						ChatClient.ChatClientRequestSpec requestSpec = chatClient.prompt()
								.system(sp -> sp.param("customerContext", customerContext)
										.param("userLanguage", language).param("clarifyHint", clarifyHint))
								.messages(history).user(userPrompt).advisors(tokenAndValidationAdvisor).options(
										GoogleGenAiChatOptions.builder().model(aiModel).temperature(temperature)
												.thinkingLevel(effectiveThinking)
												.includeThoughts(request.getIncludeThoughts())
												.googleSearchRetrieval(request.getGoogleSearchRetrieval())
												.maxOutputTokens(maxTokenOutput));

						if (log.isInfoEnabled()) {
							log.info("RequestSpec | session={} | model={} | temp={} | thinkingLevel={} | includeThoughts={} | googleSearchRetrieval={} | maxOutputTokens={}",
									sessionId, aiModel, temperature,
									effectiveThinking,
									request.getIncludeThoughts(), request.getGoogleSearchRetrieval(), maxTokenOutput);
						}

						if (selectedTools.length > 0) {
							requestSpec = requestSpec.tools(selectedTools);
						}
						if (mcpTools.length > 0) {
							requestSpec = requestSpec.toolCallbacks(mcpTools);
						}
						if (selectedTools.length > 0 || mcpTools.length > 0) {
							requestSpec = requestSpec.toolContext(Map.of("token", token, "userCode", userCode));
						}
						// step 5: Stream the response from the LLM, handling reasoning parts and
						// content chunks, and accumulate the final response for saving in Redis.
						return requestSpec.stream().chatResponse().concatMapIterable(chatResponse -> {

							List<AgentStreamResponse> events = new ArrayList<>();

							if (chatResponse == null) {
								log.warn("  Received a null ChatResponse chunk from Spring AI stream for sessionId={}",
										sessionId);
								return events;
							}

							// Usage check: agar totalTokens > promptTokens + completionTokens hai to
							// thinking tokens use hue hain
							Usage usage = chatResponse.getMetadata() != null ? chatResponse.getMetadata().getUsage()
									: null;
							if (usage != null) {
								Integer promptT = usage.getPromptTokens() != null ? usage.getPromptTokens() : 0;
								Integer compT = usage.getCompletionTokens() != null ? usage.getCompletionTokens() : 0;
								Integer totalT = usage.getTotalTokens() != null ? usage.getTotalTokens() : 0;
								int hiddenThinkingTokens = totalT - (promptT + compT);

								log.info(
										"  Token usage received from LLM for sessionId={}: promptTokens={}, completionTokens={}, totalTokens={}, estimatedThinkingTokens={}",
										sessionId, promptT, compT, totalT, hiddenThinkingTokens);
							} else {
								log.info("  No token usage metadata attached to this streaming chunk for sessionId={}",
										sessionId);
							}

							var output = chatResponse.getResult() != null ? chatResponse.getResult().getOutput() : null;

							if (output == null) {
								log.warn("[ ChatResponse result output is null for sessionId={}; skipping this chunk",
										sessionId);
								return events;
							}

							List<ReasoningPart> reasoning = output.getReasoning();
							log.info(
									" Inspecting LLM output for sessionId={}: metadata={}, hasReasoningList={}, textLength={}",
									sessionId, output.getMetadata(), output.getReasoning() != null,
									output.getText() != null ? output.getText().length() : 0);

							if (reasoning != null && !reasoning.isEmpty()) {

								String reason = reasoning.stream().map(r -> r.text()).filter(Objects::nonNull)
										.collect(Collectors.joining());

								log.info(
										"  Reasoning parts received from the LLM: partCount={}, combinedTextLength={}, combinedText={}",
										reasoning.size(), reason.length(), reason);

								log.info("   Thought: {}", reasoning);
								if (reason != null && !reason.isEmpty()) {
									thoughtChunkCount.incrementAndGet();
									log.info("  Emitting EventType.THOUGHT event to UI stream for sessionId={}",
											sessionId);

									events.add(buildStreamResponse(sessionId, reason, EventType.THOUGHT, chatResponse));
								} else {
									log.warn(
											"  ReasoningPart list was not empty (partCount={}), but extracted text is empty for sessionId={}. Model may have sent only an empty thought block or signature.",
											reasoning.size(), sessionId);
								}

							} else {
								log.info(
										"  No ReasoningPart entries present in this chunk from the LLM for sessionId={}",
										sessionId);
							}

							String text = output.getText();
							if (text != null && !text.isEmpty()) {
								responseAccumulator.append(text);

								log.info(
										"  Emitting EventType.CONTENT chunk to UI stream for sessionId={} with chunkLength={}",
										sessionId, text.length());

								events.add(buildStreamResponse(sessionId, text, EventType.CONTENT, chatResponse));
							}

							return events;
						});

					});

			Flux<AgentStreamResponse> statusStep = Boolean.TRUE.equals(request.getIncludeThoughts())
					? Flux.just(buildStreamResponse(sessionId,
							"Analyzing request for " + detectedDomains + " and querying insurance records...",
							EventType.STATUS, null))
					: Flux.empty();

			return Flux.concat(statusStep, aiStream).filter(Objects::nonNull).doOnComplete(() -> {
				String finalResponse = responseAccumulator.toString().trim();
				redisChatMemeory.saveTurn(customerNumber, userPrompt, finalResponse, primaryDomain);
				log.info(
						"  Stream completed for sessionId={} and customer={}: totalThoughtChunksEmitted={}, finalContentChars={}",
						sessionId, customerNumber, thoughtChunkCount.get(), finalResponse.length());
			});

		}).onErrorResume(ex -> {
			log.error("   Pipeline error | session={} | customer={}", sessionId, customerNumber, ex);

			String friendlyMessage = this.resolveLLMErrorMessage(ex);

			return Flux.just(buildStreamResponse(sessionId, friendlyMessage, EventType.ERROR, null));
		});
	}

	private String resolveLLMErrorMessage(Throwable ex) {
		Throwable curr = ex;
		while (curr != null) {
			String msg = curr.getMessage() != null ? curr.getMessage() : "";
			String lower = msg.toLowerCase();

			if (lower.contains("503") || lower.contains("unavailable") || lower.contains("high demand")
					|| lower.contains("overloaded")) {
				return "The AI model is currently experiencing high demand (temporary spike). Please wait a few seconds and try again.";
			}
			if (lower.contains("429") || lower.contains("resource_exhausted") || lower.contains("rate limit")
					|| lower.contains("quota")) {
				return "Too many AI requests right now. Please wait a moment and try again.";
			}
			if (lower.contains("timeout") || lower.contains("timed out")) {
				return "The AI service took too long to respond. Please try again.";
			}
			curr = curr.getCause();
		}
		return "I apologize, I encountered an issue retrieving your details. Please try again.";
	}

	private AgentStreamResponse buildStreamResponse(String sessionId, String reasoning, EventType eventType,
			ChatResponse chatResponse) {

		if (chatResponse == null || chatResponse.getResult() == null || chatResponse.getResult().getOutput() == null) {

			if (eventType != EventType.STATUS && eventType != EventType.ERROR) {
				log.warn("[AGENT-ORCHESTRATOR] ChatResponse is null or incomplete for eventType={}", eventType);
			}

			AgentStreamResponse emptyResponse = new AgentStreamResponse();
			emptyResponse.setSessionId(sessionId);
			emptyResponse.setConversationId(UUID.randomUUID().toString());
			emptyResponse.setMessageId(UUID.randomUUID().toString());
			emptyResponse.setModel(aiModel);
			emptyResponse.setContent(reasoning);
			emptyResponse.setCompleted(eventType == EventType.COMPLETE);
			emptyResponse.setTimestamp(LocalDateTime.now());
			emptyResponse.setTotalTokens(0);
			emptyResponse.setCompletionTokens(0);
			emptyResponse.setPromptTokens(0);
			emptyResponse.setEventType(eventType);
			return emptyResponse;
		}

		String modelName = (chatResponse != null && chatResponse.getMetadata() != null)
				? chatResponse.getMetadata().getModel()
				: aiModel;

		Usage usage = (chatResponse != null && chatResponse.getMetadata() != null)
				? chatResponse.getMetadata().getUsage()
				: null;

		AgentStreamResponse agentStreamResponse = new AgentStreamResponse();
		agentStreamResponse.setSessionId(sessionId);
		agentStreamResponse.setConversationId(UUID.randomUUID().toString());
		agentStreamResponse.setMessageId(UUID.randomUUID().toString());
		agentStreamResponse.setModel(modelName);
		agentStreamResponse.setContent(reasoning);
		agentStreamResponse.setCompleted(eventType == EventType.COMPLETE);
		agentStreamResponse.setTimestamp(LocalDateTime.now());
		agentStreamResponse
				.setTotalTokens(usage != null && usage.getTotalTokens() != null ? usage.getTotalTokens() : 0);
		agentStreamResponse.setCompletionTokens(
				usage != null && usage.getCompletionTokens() != null ? usage.getCompletionTokens() : 0);
		agentStreamResponse
				.setPromptTokens(usage != null && usage.getPromptTokens() != null ? usage.getPromptTokens() : 0);

		agentStreamResponse.setEventType(eventType);

		return agentStreamResponse;
	}

	public GoogleGenAiThinkingLevel resolveThinkingLevel(String thinkingLevel) {

		GoogleGenAiThinkingLevel level = GoogleGenAiThinkingLevel.LOW;

		if (thinkingLevel != null && !thinkingLevel.isBlank()) {
			try {
				level = GoogleGenAiThinkingLevel.valueOf(thinkingLevel.toUpperCase());
			} catch (IllegalArgumentException e) {
				log.warn("   Invalid thinking level provided: {}. Defaulting to LOW.", thinkingLevel);
			}
		}

		return level;
	}

	private Flux<AgentStreamResponse> streamWithModelFallback(List<String> models, int index, String sessionId,
			BiFunction<String, AtomicBoolean, Flux<AgentStreamResponse>> modelStreamBuilder) {

		String currentModel = models.get(index);
		AtomicBoolean hasEmittedContent = new AtomicBoolean(false);

		return modelStreamBuilder.apply(currentModel, hasEmittedContent).timeout(Duration.ofSeconds(12))
				.onErrorResume(ex -> {
					boolean canSwitch = !hasEmittedContent.get() && aiModelRouterService.isRetryableModelError(ex)
							&& index + 1 < models.size();

					if (canSwitch) {
						aiModelRouterService.markModelDown(currentModel, ex.getClass().getSimpleName());
						String nextModel = models.get(index + 1);
						log.warn("[MODEL-FAILOVER] {} failed -> switching to {} | session={}", currentModel, nextModel,
								sessionId);
						return Flux.concat(
								Flux.just(buildStreamResponse(sessionId, "Switching to backup AI model...",
										EventType.STATUS, null)),
								streamWithModelFallback(models, index + 1, sessionId, modelStreamBuilder));
					}
					log.error("   Pipeline error | model={} | session={}", currentModel, sessionId, ex);
					return Flux.just(buildStreamResponse(sessionId, resolveLLMErrorMessage(ex), EventType.ERROR, null));
				});
	}

	// services changes done
}