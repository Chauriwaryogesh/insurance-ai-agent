package com.insurance.agent.ai.service;

import com.insurance.agent.ai.dto.ChatPdfRequestDTO;

public interface ITemplateService {

	byte[] generatePdf(String templateCode, String templateType, String templateStatus, String userCode, String token,
			String userLanguage, String sourceSystem, ChatPdfRequestDTO request);

}
