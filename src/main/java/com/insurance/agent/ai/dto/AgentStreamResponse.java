package com.insurance.agent.ai.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.insurance.agent.ai.enums.EventType;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Data
@Getter
@Setter
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.ALWAYS)
@JsonIgnoreProperties(ignoreUnknown = true)
@RequiredArgsConstructor
public class AgentStreamResponse {
	private final static Long serialVersionUID = 1L;
	private String sessionId;
	private String conversationId;
	private String messageId;
	private String model; // TOKEN, STATUS, ERROR, COMPLETE
	private String content; // Streaming token
	private boolean completed;
	private LocalDateTime timestamp;
	private int totalTokens;
	private int completionTokens;
	private int promptTokens;
	
	private EventType eventType;
}
