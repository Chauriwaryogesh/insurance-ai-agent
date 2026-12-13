package com.insurance.agent.ai.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body sent by agent.html to POST /v1/generate-pdf.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ChatPdfRequestDTO {

	private String customerNumber;
	private String sessionId;
	private String conversationId;
	private String exportedAt;

	@NotEmpty(message = "At least one chat message is required to generate PDF")
	private List<ChatMessageItem> messages;

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class ChatMessageItem {
		private String role; // "user" or "assistant"
		private String content;
		private String model;
		private Integer totalTokens;
		private String timestamp;
	}
}