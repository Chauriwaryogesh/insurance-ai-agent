package com.insurance.agent.ai.routing;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.insurance.agent.mcp.enums.ToolDomain;

import lombok.extern.slf4j.Slf4j;

/**
 * Fine-grained 3-Layer IntentRouter mapping queries to ONLY 1 of 9 compact sub-domains
 * (4-8 tools each) to cut Gemini tool-schema tokens by ~65-75% on free tier.
 */
@Component
@Slf4j
public class IntentRouter {

	private static final Map<ToolDomain, List<String>> DOMAIN_KEYWORDS = new EnumMap<>(ToolDomain.class);

	static {
		DOMAIN_KEYWORDS.put(ToolDomain.CUSTOMER_CONTACT, List.of(
				"email", "mail", "phone", "mobile", "whatsapp", "contact", "instagram", "facebook",
				"social", "emergency", "address", "city", "pincode", "zipcode", "street"));

		DOMAIN_KEYWORDS.put(ToolDomain.CUSTOMER_PROFILE, List.of(
				"profile", "my name", "full name", "dob", "date of birth", "birth", "age", "gender",
				"smoker", "fcu", "fraud", "active", "account status", "usercode", "user code"));

		DOMAIN_KEYWORDS.put(ToolDomain.CUSTOMER_KYC, List.of(
				"kyc", "aadhaar", "aadhar", "pan", "driving license", "dl", "document", "documents",
				"verification", "verified", "unverified", "rejected reason", "confidence score"));

		DOMAIN_KEYWORDS.put(ToolDomain.POLICY_BANK, List.of(
				"bank account", "default bank", "linked bank", "ifsc", "credit score", "credit report",
				"eligible for debit", "last debit", "bank verification"));

		DOMAIN_KEYWORDS.put(ToolDomain.POLICY_BENEFICIARY, List.of(
				"beneficiary", "beneficiaries", "nominee", "nominees", "allocation", "share percentage",
				"relationship"));

		DOMAIN_KEYWORDS.put(ToolDomain.POLICY_CORE, List.of(
				"policy", "policies", "sum assured", "maturity", "tenure", "lapse", "expiry", "expired",
				"premium", "auto debit", "autodebit", "grace period", "claim registered", "surrender",
				"workitem", "complaint"));

		DOMAIN_KEYWORDS.put(ToolDomain.PAYMENT_MODE, List.of(
				"upi", "vpa", "utr", "neft", "rtgs", "imps", "bank transfer", "credit card",
				"debit card", "card", "cheque", "check", "dishonour", "bounce", "mandate"));

		DOMAIN_KEYWORDS.put(ToolDomain.PAYMENT_ATTEMPTS, List.of(
				"attempt", "attempts", "failed", "failure", "reversed", "reversal", "declined",
				"gateway", "order id", "reference no", "authorization code", "wallet", "paid by"));

		DOMAIN_KEYWORDS.put(ToolDomain.PAYMENT_SUMMARY, List.of(
				"payment", "payments", "paid", "unpaid", "installment", "installments", "emi",
				"overdue", "late fee", "late days", "due date", "settlement", "transaction", "txn",
				"approved by", "cancelled", "cancellation", "receipt"));
	}

	private static final List<String> GREETING_KEYWORDS = List.of(
			"hi", "hello", "hey", "good morning", "good afternoon", "good evening", "thanks", "thank you");

	private static final String CLASSIFIER_SYSTEM_PROMPT = """
			Classify the insurance query into 1-2 labels from:
			CUSTOMER_PROFILE, CUSTOMER_CONTACT, CUSTOMER_KYC,
			POLICY_CORE, POLICY_BANK, POLICY_BENEFICIARY,
			PAYMENT_SUMMARY, PAYMENT_ATTEMPTS, PAYMENT_MODE,
			GENERAL, CLARIFY.
			Reply ONLY with comma-separated uppercase labels. No explanation.
			""";

	private final ChatClient classifierChatClient;

	@Value("${spring.ai.google.genai.chat.options.model}")
	private String aiModel;

	@Value("${spring.ai.google.genai.chat.options.temperature :0.0}")
	private Double temperature;
	
	public IntentRouter(ChatClient.Builder chatClientBuilder) {
		this.classifierChatClient = chatClientBuilder.build();
	}

	public Set<ToolDomain> detectDomains(String userPrompt, String lastUserMessage, ToolDomain lastDomain) {
		if (userPrompt == null || userPrompt.trim().isEmpty()) {
			return EnumSet.of(ToolDomain.CLARIFY);
		}

		String normalized = userPrompt.toLowerCase(Locale.ROOT).trim();

		if (isPureGreeting(normalized)) {
			log.info("[INTENT-ROUTER] Layer=1 (Greeting) | domains=[GENERAL] | extraTokens=0");
			return EnumSet.of(ToolDomain.GENERAL);
		}

		// Layer 1: Score all 9 fine-grained sub-domains (0 tokens)
		int bestScore = 0;
		Set<ToolDomain> topDomains = EnumSet.noneOf(ToolDomain.class);

		for (Map.Entry<ToolDomain, List<String>> entry : DOMAIN_KEYWORDS.entrySet()) {
			int score = scoreKeywords(normalized, entry.getValue());
			if (score > bestScore) {
				bestScore = score;
				topDomains = EnumSet.of(entry.getKey());
			} else if (score > 0 && score == bestScore) {
				topDomains.add(entry.getKey());
			}
		}

		// Single clear winner -> return immediately with 0 extra LLM tokens
		if (bestScore > 0 && topDomains.size() == 1) {
			log.info("[INTENT-ROUTER] Layer=1 (Keyword) | domains={} | score={} | extraTokens=0",
					topDomains, bestScore);
			return topDomains;
		}

		// Layer 2: Short follow-up carry-over from Redis lastDomain (0 tokens)
		if (bestScore == 0 && lastDomain != null && isShortFollowUp(normalized)) {
			log.info("[INTENT-ROUTER] Layer=2 (Redis-CarryOver) | domains=[{}] | extraTokens=0", lastDomain);
			return EnumSet.of(lastDomain);
		}

		// Layer 3: Tiny tool-free Gemini classifier (~70 tokens) for ties/ambiguous/non-English
		return classifyWithLlm(userPrompt, lastUserMessage, topDomains);
	}

	private Set<ToolDomain> classifyWithLlm(String userPrompt, String lastUserMessage, Set<ToolDomain> hints) {
		long start = System.currentTimeMillis();
		try {
			String input = (lastUserMessage != null && !lastUserMessage.isBlank())
					? "Previous: " + lastUserMessage + "\nQuery: " + userPrompt
					: "Query: " + userPrompt;

			ChatResponse response = classifierChatClient.prompt()
					.system(CLASSIFIER_SYSTEM_PROMPT)
					.user(input)
					.options(ChatOptions.builder().model(aiModel).temperature(temperature).maxTokens(20))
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

			Set<ToolDomain> parsed = parseLabels(raw);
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

	private Set<ToolDomain> parseLabels(String raw) {
		Set<ToolDomain> result = EnumSet.noneOf(ToolDomain.class);
		for (String token : raw.split("[,\\s]+")) {
			String clean = token.replaceAll("[^A-Z_]", "");
			if (clean.isEmpty()) continue;
			try {
				result.add(ToolDomain.valueOf(clean));
			} catch (IllegalArgumentException ignored) {
			}
		}
		return result;
	}

	private int scoreKeywords(String text, List<String> keywords) {
		int score = 0;
		for (String kw : keywords) {
			if (text.contains(kw)) score++;
		}
		return score;
	}

	private boolean isPureGreeting(String normalized) {
		return normalized.length() <= 25 && GREETING_KEYWORDS.stream().anyMatch(normalized::equals);
	}

	private boolean isShortFollowUp(String normalized) {
		String[] words = normalized.split("\\s+");
		return words.length <= 6 && (normalized.contains("more") || normalized.contains("details")
				|| normalized.contains("why") || normalized.contains("when") || normalized.contains("second")
				|| normalized.contains("last") || normalized.contains("that") || normalized.contains("it"));
	}
}