package com.insurance.agent.ai.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.insurance.agent.ai.dto.AgentRequest;
import com.insurance.agent.ai.dto.AgentStreamResponse;
import com.insurance.agent.ai.exception.BusinessException;
import com.insurance.agent.ai.service.IAgentOrchestrationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/insurance-ai")
@RequiredArgsConstructor
@Slf4j
public class AgentController {

	private final IAgentOrchestrationService agentOrchestrator;

	@PostMapping(value = "/v1/stream-ask", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public Flux<AgentStreamResponse> handleAiRequest(@RequestBody AgentRequest request,
			@RequestHeader(value = "userCode", required = true) String userCode,
			@RequestHeader(value = "token", required = true) String token,
			@RequestHeader(value = "userLanguage", required = false, defaultValue = "en") String userLanguage,
			@RequestHeader(value = "sourceSystem", required = false,defaultValue="WEB") String sourceSystem) {

		if(token == null|| token.isEmpty() ) {
			throw new BusinessException("400","ASK STREAM TOKEN","Token is mandatory");
		}
		
		if(userCode == null|| userCode.isEmpty() ) {
			throw new BusinessException("400","ASK STREAM TOKEN","UserCode is mandatory");
		}
		
		log.info("Received /v1/ask request for UserCode: {}, UserLanguage: {}, SourceSystem: {}", userCode,
				userLanguage, sourceSystem);

		return agentOrchestrator.processAgenticRequest(request, userCode, token, userLanguage, sourceSystem);

	}

}
