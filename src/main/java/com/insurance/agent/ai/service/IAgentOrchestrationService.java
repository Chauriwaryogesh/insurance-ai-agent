package com.insurance.agent.ai.service;

import com.insurance.agent.ai.dto.AgentRequest;
import com.insurance.agent.ai.dto.AgentStreamResponse;

import reactor.core.publisher.Flux;

public interface IAgentOrchestrationService {

	Flux<AgentStreamResponse> processAgenticRequest(AgentRequest request, String userCode, String token,
			String userLanguage, String sourceSystem);

}
