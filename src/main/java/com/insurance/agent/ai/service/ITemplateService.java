package com.insurance.agent.ai.service;

import java.util.Map;

import com.insurance.agent.ai.dto.ChatPdfRequestDTO;

public interface ITemplateService {

	Map<String, Object> generatePdf(String templateCode, String templateType, String templateStatus, String userCode, String token,
			String userLanguage, String sourceSystem, ChatPdfRequestDTO request);

}
