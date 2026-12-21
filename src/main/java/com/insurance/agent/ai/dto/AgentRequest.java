package com.insurance.agent.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.google.genai.gaos.models.interactions.ThinkingLevel.ThinkingLevelEnum;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
@Setter
@Getter
@ToString
public class AgentRequest {

	private String userCode;
	
	@NotNull(message = "Prompt cannot be null")
	@NotBlank(message = "Prompt cannot be blank")
	private String prompt;
	private String sessionId;
	private String conversationId;
	private String customerNumber;
	
	private ThinkingLevelEnum thinkingLevel = ThinkingLevelEnum.LOW;
	private Boolean googleSearchRetrieval= Boolean.FALSE;
	private Boolean includeThoughts = Boolean.FALSE;

}
