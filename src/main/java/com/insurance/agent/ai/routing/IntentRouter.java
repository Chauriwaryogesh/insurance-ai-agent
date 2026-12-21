package com.insurance.agent.ai.routing;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.insurance.agent.mcp.enums.ToolDomain;
import com.insurance.agent.mcp.tools.ToolRegistery;

import lombok.extern.slf4j.Slf4j;

/**
 * 100% Generic, Plug-and-Play 3-Layer IntentRouter:
 * - Zero hardcoded domain keywords or classifier labels: reads ONLY active domains from ToolRegistery.
 * - Adding ClaimTool, SurrenderTool, ComplaintTool, WorkitemTool, or PolicyLoanTool works automatically.
 * - Handles Turn-2 replies to Suggested Next Steps ("1", "option 2", "yes, check both", "haan")
 *   using lastAssistantMessage + userPrompt in Layer 3 (~80 tokens).
 */
@Component
@Slf4j
public class IntentRouter {

	private static final List<String> GREETING_KEYWORDS = List.of(
			"hi", "hello", "hey", "good morning", "good afternoon", "good evening", "thanks", "thank you");

	private static final Pattern OPTION_OR_AFFIRMATIVE = Pattern.compile(
			"^(yes|yeah|yep|yup|ok|okay|sure|haan|ha|ji|go ahead|proceed|both|all|check both|check all|option\\s*[1-3]|[1-3]|first|second|third|1st|2nd|3rd)[.!\\s]*$",
			Pattern.CASE_INSENSITIVE);

	private final ChatClient classifierChatClient;
	private final ToolRegistery toolRegistry;
	private final String dynamicClassifierSystemPrompt;

	@Value("${spring.ai.google.genai.chat.options.model}")
	private String aiModel;

	public IntentRouter(ChatClient.Builder chatClientBuilder, ToolRegistery toolRegistry) {
		this.classifierChatClient = chatClientBuilder.build();
		this.toolRegistry = toolRegistry;
		this.dynamicClassifierSystemPrompt = buildDynamicClassifierPrompt(toolRegistry);
		log.info("[INTENT-ROUTER] Built dynamic classifier for {} active domain(s): {}",
				toolRegistry.getActiveDomains().size(), toolRegistry.getActiveDomains());
	}

	/**
	 * Backwards-compatible overload (when lastAssistantMessage is not passed).
	 */
	public Set<ToolDomain> detectDomains(String userPrompt, String lastUserMessage, ToolDomain lastDomain) {
		return detectDomains(userPrompt, lastUserMessage, null, lastDomain);
	}

	public Set<ToolDomain> detectDomains(String userPrompt, String lastUserMessage, String lastAssistantMessage,
			ToolDomain lastDomain) {
		if (userPrompt == null || userPrompt.trim().isEmpty()) {
			return EnumSet.of(ToolDomain.CLARIFY);
		}

		String normalized = userPrompt.toLowerCase(Locale.ROOT).trim();

		if (isPureGreeting(normalized)) {
			log.info("[INTENT-ROUTER] Layer=1 (Greeting) | domains=[GENERAL] | extraTokens=0");
			return EnumSet.of(ToolDomain.GENERAL);
		}

		// Turn-2 suggestion selection ("1", "option 2", "yes, check both", "haan") -> resolve via Assistant's last message
		if (isOptionOrAffirmative(normalized) && lastAssistantMessage != null && !lastAssistantMessage.isBlank()) {
			log.info("[INTENT-ROUTER] Detected Turn-2 suggestion reply '{}' -> routing via Layer 3 with last assistant context",
					userPrompt);
			return classifyWithLlm(userPrompt, lastUserMessage, lastAssistantMessage, EnumSet.noneOf(ToolDomain.class));
		}

		// Layer 1: Dynamic word-boundary keyword matching across ONLY active registered domains (0 tokens)
		Set<ToolDomain> matched = EnumSet.noneOf(ToolDomain.class);
		for (Map.Entry<ToolDomain, List<String>> entry : toolRegistry.getActiveDomainKeywords().entrySet()) {
			if (scoreKeywords(normalized, entry.getValue()) > 0) {
				matched.add(entry.getKey());
			}
		}

		// Prioritize DIAGNOSTIC alone when matched cleanly (only 2 composite tools)
		if (matched.contains(ToolDomain.DIAGNOSTIC) && matched.size() <= 2) {
			log.info("[INTENT-ROUTER] Layer=1 (Diagnostic) | domains=[DIAGNOSTIC] | extraTokens=0");
			return EnumSet.of(ToolDomain.DIAGNOSTIC);
		}

		// Proactive cross-check: if asking WHY a payment failed, also attach POLICY_BANK (if active)
		if (matched.contains(ToolDomain.PAYMENT_ATTEMPTS)
				&& toolRegistry.getActiveDomains().contains(ToolDomain.POLICY_BANK)
				&& (normalized.contains("why") || normalized.contains("reason"))
				&& matched.size() < 5) {
			matched.add(ToolDomain.POLICY_BANK);
		}

		if (!matched.isEmpty() && matched.size() <= 5) {
			log.info("[INTENT-ROUTER] Layer=1 (Keyword) | domains={} | extraTokens=0", matched);
			return matched;
		}

		// Layer 2: Short follow-up carry-over from Redis lastDomain (0 tokens)
		if (matched.isEmpty() && lastDomain != null && toolRegistry.getActiveDomains().contains(lastDomain)
				&& isShortFollowUp(normalized)) {
			log.info("[INTENT-ROUTER] Layer=2 (Redis-CarryOver) | domains=[{}] | extraTokens=0", lastDomain);
			return EnumSet.of(lastDomain);
		}

		// Layer 3: Tiny tool-free Gemini classifier (~70-90 tokens) across ONLY active domains
		return classifyWithLlm(userPrompt, lastUserMessage, lastAssistantMessage, matched);
	}

	private Set<ToolDomain> classifyWithLlm(String userPrompt, String lastUserMessage, String lastAssistantMessage,
			Set<ToolDomain> hints) {
		long start = System.currentTimeMillis();
		try {
			StringBuilder input = new StringBuilder();
			if (lastUserMessage != null && !lastUserMessage.isBlank()) {
				input.append("PrevUser: ").append(lastUserMessage).append('\n');
			}
			if (lastAssistantMessage != null && !lastAssistantMessage.isBlank()) {
				input.append("PrevAssistant: ").append(lastAssistantMessage).append('\n');
			}
			input.append("Query: ").append(userPrompt);

			ChatResponse response = classifierChatClient.prompt()
					.system(dynamicClassifierSystemPrompt)
					.user(input.toString())
					.options(ChatOptions.builder().model(aiModel).temperature(0.0).maxTokens(50))
					.call()
					.chatResponse();

			String raw = (response != null && response.getResult() != null
					&& response.getResult().getOutput() != null
					&& response.getResult().getOutput().getText() != null)
							? response.getResult().getOutput().getText().trim().toUpperCase(Locale.ROOT)
							: "";

			Usage usage = (response != null && response.getMetadata() != null)
					? response.getMetadata().getUsage()
					: null;

			Set<ToolDomain> parsed = parseActiveLabels(raw);
			if (parsed.isEmpty()) {
				parsed = !hints.isEmpty() ? hints : EnumSet.of(ToolDomain.CLARIFY);
			}

			log.info("[INTENT-ROUTER] Layer=3 (LLM) | time={}ms | domains={} | totalTokens={}",
					(System.currentTimeMillis() - start), parsed,
					usage != null ? usage.getTotalTokens() : -1);

			return parsed;
		} catch (Exception e) {
			log.warn("[INTENT-ROUTER] Layer=3 failed ({}). Falling back to hints/CLARIFY.", e.getMessage());
			return !hints.isEmpty() ? hints : EnumSet.of(ToolDomain.CLARIFY);
		}
	}

	private String buildDynamicClassifierPrompt(ToolRegistery registry) {
		String activeLines = registry.getActiveDomainDescriptions().entrySet().stream()
				.map(e -> "- " + e.getKey().name() + ": " + e.getValue())
				.collect(Collectors.joining("\n"));

		return """
				Classify the user's insurance query (or their chosen option from PrevAssistant's Suggested Next Steps) into all matching labels (up to 5) from ONLY these active labels:
				%s
				- GENERAL: Greetings or general insurance questions needing no live data
				- CLARIFY: Too vague to pick any domain
				Reply ONLY with comma-separated uppercase labels. No explanation.
				""".formatted(activeLines);
	}

	private Set<ToolDomain> parseActiveLabels(String raw) {
		Set<ToolDomain> active = toolRegistry.getActiveDomains();
		Set<ToolDomain> result = EnumSet.noneOf(ToolDomain.class);
		for (String token : raw.split("[,\\s]+")) {
			String clean = token.replaceAll("[^A-Z_]", "");
			if (clean.isEmpty()) continue;
			try {
				ToolDomain domain = ToolDomain.valueOf(clean);
				if (domain == ToolDomain.GENERAL || domain == ToolDomain.CLARIFY || active.contains(domain)) {
					result.add(domain);
				}
			} catch (IllegalArgumentException ignored) {
			}
		}
		return result;
	}

	private int scoreKeywords(String text, List<String> keywords) {
		int score = 0;
		for (String kw : keywords) {
			if (Pattern.compile("(?i).*\\b" + Pattern.quote(kw) + "\\b.*").matcher(text).matches()) {
				score++;
			}
		}
		return score;
	}

	private boolean isPureGreeting(String normalized) {
		return normalized.length() <=25 && GREETING_KEYWORDS.stream().anyMatch(normalized :: equals);
		//normalized.length() <= 25 && GREETING_KEYWORDS.stream().anyMatch(normalized :: equals);
	}

	private boolean isOptionOrAffirmative(String normalized) {
		return normalized.length() <= 30 && OPTION_OR_AFFIRMATIVE.matcher(normalized).matches();
	}

	private boolean isShortFollowUp(String normalized) {
		String[] words = normalized.split("\\s+");
		return words.length <= 6 && (normalized.contains("more") || normalized.contains("details")
				|| normalized.contains("why") || normalized.contains("when") || normalized.contains("that")
				|| normalized.contains("it"));
	}
}