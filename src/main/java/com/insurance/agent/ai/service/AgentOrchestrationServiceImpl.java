package com.insurance.agent.ai.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.agent.ai.annotation.TrackAIResponseTime;
import com.insurance.agent.ai.dto.AgentRequest;
import com.insurance.agent.ai.dto.AgentStreamResponse;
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

	@Value("${spring.ai.google.genai.chat.options.model}")
	private String aiModel;

	@Value("${spring.ai.google.genai.chat.options.temperature :0.7}")
	private Double temperature;

	@Override
	@TrackAIResponseTime
	public Flux<AgentStreamResponse> processAgenticRequest(AgentRequest request, String userCode, String token,
			String userLanguage, String sourceSystem) {

		final String sessionId = request.getSessionId() != null ? request.getSessionId() : UUID.randomUUID().toString();
		final String customerNumber = request.getCustomerNumber();
		final String userPrompt = request.getPrompt();
		final String language = (userLanguage != null && !userLanguage.isBlank()) ? userLanguage : "English";

		if (log.isInfoEnabled()) {
			log.info("[AGENT-ORCHESTRATOR] Start | session={} | customer={} | lang={} | source={}", sessionId,
					customerNumber, language, sourceSystem);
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

			// STEP 2: Detect Intent (3-layer funnel) & auto-fetch ONLY matching
			// AiAgentTools
			// Set<ToolDomain> detectedDomains = intentRouter.detectDomains(userPrompt,
			// lastUserMsg, lastDomain);
			Object[] selectedTools = toolRegistry.getToolsFor(detectedDomains);

			// MCP tool call Register

			ToolCallback[] mcpTools = toolRegistry.getMcpCallbacksFor(detectedDomains);
			
			ToolDomain primaryDomain = detectedDomains.stream().findFirst().orElse(ToolDomain.GENERAL);

			try {
				
				if(log.isInfoEnabled())
				log.info("MCP tools found for calling {}", new ObjectMapper().writeValueAsString(mcpTools));
			} catch (JsonProcessingException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
			if (log.isInfoEnabled()) {
				log.info(
						"[AGENT-ORCHESTRATOR] Detected | session={} | domains={} | primaryDomain={} | exposedToolBeans={}",
						sessionId, detectedDomains, primaryDomain, selectedTools.length);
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
			ChatClient.ChatClientRequestSpec requestSpec = chatClient.prompt()
					.system(sp -> sp.param("customerContext", customerContext).param("userLanguage", language)
							.param("clarifyHint", clarifyHint))
					.messages(history).user(userPrompt).advisors(tokenAndValidationAdvisor)
					.options(ChatOptions.builder().model(aiModel).temperature(temperature));

			if (selectedTools.length > 0) {
				requestSpec = requestSpec.tools(selectedTools)
						.toolContext(Map.of("token", token, "userCode", userCode));
			}
			if (selectedTools.length > 0) {
				requestSpec = requestSpec.toolCallbacks(mcpTools);
			}

			// STEP 5: Stream response, accumulate text, and map each chunk to
			// AgentStreamResponse
			StringBuilder responseAccumulator = new StringBuilder();

			return requestSpec.stream().chatResponse().map(chatResponse -> {
				String chunk = "";
				if (chatResponse.getResult() != null && chatResponse.getResult().getOutput() != null
						&& chatResponse.getResult().getOutput().getText() != null) {
					chunk = chatResponse.getResult().getOutput().getText();
					responseAccumulator.append(chunk);
				}
				return buildStreamResponse(sessionId, chunk, "STREAMING", chatResponse);
			}).filter(resp -> resp != null)
					// STEP 6: Save completed turn (prompt + response) to Redis (auto-trimmed to
					// last 5 turns)
					.doOnComplete(() -> {
						String finalResponse = responseAccumulator.toString().trim();
						redisChatMemeory.saveTurn(customerNumber, userPrompt, finalResponse, primaryDomain);
						log.info("[AGENT-ORCHESTRATOR] Completed | session={} | customer={} | outputChars={}",
								sessionId, customerNumber, finalResponse.length());
					});

		})
				// STEP 7: Graceful error fallback
				.onErrorResume(ex -> {
					log.error("[AGENT-ORCHESTRATOR] Pipeline error | session={} | customer={}", sessionId,
							customerNumber, ex);
					return Flux.just(buildStreamResponse(sessionId,
							"I apologize, I encountered an issue retrieving your details. Please try again.", "ERROR",
							null));
				});
	}

	private AgentStreamResponse buildStreamResponse(String sessionId, String chunk, String status,
			ChatResponse chatResponse) {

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
		agentStreamResponse.setContent(chunk);
		agentStreamResponse.setCompleted("COMPLETE".equals(status));
		agentStreamResponse.setTimestamp(LocalDateTime.now());
		agentStreamResponse
				.setTotalTokens(usage != null && usage.getTotalTokens() != null ? usage.getTotalTokens() : 0);
		agentStreamResponse.setCompletionTokens(
				usage != null && usage.getCompletionTokens() != null ? usage.getCompletionTokens() : 0);
		agentStreamResponse
				.setPromptTokens(usage != null && usage.getPromptTokens() != null ? usage.getPromptTokens() : 0);

		return agentStreamResponse;
	}
}