package com.insurance.agent.mcp.logger;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.agent.mcp.model.CustomerDTO;
import com.insurance.agent.mcp.model.KycVerificationResponseDTO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Shared JSON payload and estimated Gemini token-size logger for all MCP tools
 * (CustomerTool, PolicyTool, PaymentTool, etc.).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class McpTokenSizeLogger {

	/**
	 * Gemini tokenizes structured JSON at roughly ~3.5 to 4 characters per token.
	 * Using 4.0 chars/token gives a fast, zero-latency local estimate without extra
	 * API calls.
	 */
	private static final double CHARS_PER_TOKEN = 4.0;

	private final ObjectMapper objectMapper;

	@Value("${mcp.logging.token-warn-threshold:1500}")
	private int tokenWarnThreshold;

	/**
	 * Logs execution time, JSON size (chars/bytes), and estimated Gemini token
	 * count for any MCP tool response. When DEBUG logging is enabled, also logs
	 * token savings compared to sending the raw DTO list.
	 */
	public <T> T logAndReturn(String toolName, long startTimeMs, List<?> rawRecords, T lightweightPayload) {
		long elapsedMs = System.currentTimeMillis() - startTimeMs;
		try {
			String payloadJson = objectMapper.writeValueAsString(lightweightPayload);
			int payloadChars = payloadJson.length();
			int payloadBytes = payloadJson.getBytes(StandardCharsets.UTF_8).length;
			int estimatedTokens = estimateGeminiTokens(payloadChars);
			int recordCount = rawRecords == null ? 0 : rawRecords.size();

			log.info(
					"[MCP-TOKEN-METRICS] tool={} | time={}ms | records={} | jsonChars={} | jsonBytes={} | estGeminiTokens={}",
					toolName, elapsedMs, recordCount, payloadChars, payloadBytes, estimatedTokens);

			if (estimatedTokens > tokenWarnThreshold) {
				log.warn(
						"[MCP-TOKEN-WARNING] tool={} exceeded token threshold ({} > {} est. tokens). Consider narrowing projection.",
						toolName, estimatedTokens, tokenWarnThreshold);
			}

			if (log.isDebugEnabled()) {
				logSavingsComparison(toolName, rawRecords, estimatedTokens, payloadJson);
			}
		} catch (JsonProcessingException e) {
			log.warn("[MCP-TOKEN-METRICS] tool={} | time={}ms | Failed to serialize payload for token estimation: {}",
					toolName, elapsedMs, e.getMessage());
		}
		return lightweightPayload;
	}

	private void logSavingsComparison(String toolName, List<?> rawRecords, int estimatedTokens, String payloadJson) {
		try {
			int fullChars = measureFullPayloadChars(rawRecords);
			int fullEstimatedTokens = estimateGeminiTokens(fullChars);
			int savedTokens = Math.max(0, fullEstimatedTokens - estimatedTokens);
			double reductionPct = fullEstimatedTokens > 0 ? ((double) savedTokens / fullEstimatedTokens) * 100.0 : 0.0;

			log.debug(
					"[MCP-TOKEN-SAVINGS] tool={} | fullEstTokens={} -> lightEstTokens={} | savedTokens={} ({}% reduction) | payload={}",
					toolName, fullEstimatedTokens, estimatedTokens, savedTokens, String.format("%.1f", reductionPct),
					payloadJson);
		} catch (JsonProcessingException e) {
			log.debug("[MCP-TOKEN-SAVINGS] tool={} | Unable to compute full payload comparison: {}", toolName,
					e.getMessage());
		}
	}

	/**
	 * Estimates full DTO JSON size while avoiding Base64 allocation for any
	 * CustomerDTO containing binary KYC documentContent byte[] payloads.
	 */
	private int measureFullPayloadChars(List<?> rawRecords) throws JsonProcessingException {
		if (rawRecords == null || rawRecords.isEmpty()) {
			return 2; // "[]"
		}
		long extraBinaryBase64Chars = 0;
		for (Object item : rawRecords) {
			if (item instanceof CustomerDTO customer && customer.getKycDocument() != null) {
				for (KycVerificationResponseDTO doc : customer.getKycDocument()) {
					if (doc.getDocumentContent() != null) {
						extraBinaryBase64Chars += (long) Math.ceil(doc.getDocumentContent().length * 4.0 / 3.0);
					}
				}
			}
		}
		if (extraBinaryBase64Chars > 0) {
			int approxMetadataChars = rawRecords.size() * 1200;
			return (int) Math.min(Integer.MAX_VALUE, approxMetadataChars + extraBinaryBase64Chars);
		}
		return objectMapper.writeValueAsString(rawRecords).length();
	}

	public static int estimateGeminiTokens(int charCount) {
		return charCount <= 0 ? 0 : (int) Math.ceil(charCount / CHARS_PER_TOKEN);
	}
}
