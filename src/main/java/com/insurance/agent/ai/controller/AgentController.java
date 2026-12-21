package com.insurance.agent.ai.controller;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.insurance.agent.ai.clientInfo.ClientInformationImpl;
import com.insurance.agent.ai.dto.AgentRequest;
import com.insurance.agent.ai.dto.AgentStreamResponse;
import com.insurance.agent.ai.dto.ChatPdfRequestDTO;
import com.insurance.agent.ai.dto.ClientMasterResponseDTO;
import com.insurance.agent.ai.exception.BusinessException;
import com.insurance.agent.ai.service.IAgentOrchestrationService;
import com.insurance.agent.ai.service.ITemplateService;
import com.insurance.agent.ai.util.DateUtil;
import com.insurance.agent.mcp.response.ResponseEntity;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/insurance-ai")
@RequiredArgsConstructor
@Slf4j
public class AgentController {

	private final IAgentOrchestrationService agentOrchestrator;
	private final ITemplateService templateServiceImpl;
	private final ClientInformationImpl clientInformationImpl;

	@PostMapping(value = "/v1/stream-ask", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public Flux<AgentStreamResponse> handleAiRequest(@RequestBody AgentRequest request,
			@RequestHeader(value = "userCode", required = true) String userCode,
			@RequestHeader(value = "token", required = true) String token,
			@RequestHeader(value = "userLanguage", required = false, defaultValue = "en") String userLanguage,
			@RequestHeader(value = "sourceSystem", required = false, defaultValue = "WEB") String sourceSystem) {

		if (token == null || token.isEmpty()) {
			throw new BusinessException("400", "ASK STREAM TOKEN", "Token is mandatory");
		}

		if (userCode == null || userCode.isEmpty()) {
			throw new BusinessException("400", "ASK STREAM TOKEN", "UserCode is mandatory");
		}

		log.info("Received /v1/ask request for UserCode: {}, UserLanguage: {}, SourceSystem: {}", userCode,
				userLanguage, sourceSystem);

		return agentOrchestrator.processAgenticRequest(request, userCode, token, userLanguage, sourceSystem);

	}

	// generate PDF and fetch Template from DB

	@PostMapping(value = "/v1/generate-pdf", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_PDF_VALUE)
	public org.springframework.http.ResponseEntity<Object> generatePdf(
			@RequestParam(value = "templateCode", required = true) String templateCode,
			@RequestParam(value = "templateType", required = true) String templateType,
			@RequestParam(value = "templateStatus", required = true, defaultValue = "Active") String templateStatus,
			@RequestHeader(value = "userCode", required = true) String userCode,
			@RequestHeader(value = "token", required = true) String token,
			@RequestHeader(value = "userLanguage", required = false, defaultValue = "en") String userLanguage,
			@RequestHeader(value = "sourceSystem", required = false, defaultValue = "WEB") String sourceSystem,
			@Valid @RequestBody ChatPdfRequestDTO request) {

		Map<String, Object> templateData = templateServiceImpl.generatePdf(templateCode, templateType, templateStatus,
				userCode, token, userLanguage, sourceSystem, request);

		String safeCust = (request.getCustomerNumber() != null && !request.getCustomerNumber().isBlank())
				? request.getCustomerNumber().replaceAll("[^A-Za-z0-9_-]", "")
				: "session";

		String companyName = (String) templateData.get("COMPANY_NAME");

		String safeCompany = (companyName != null && !companyName.isBlank())
		        ? companyName.trim().split("[\\s,]+")[0].replaceAll("[^A-Za-z0-9_-]", "")
		        : "InsuranceAI";
		//String[] parts = companyName.split(",");

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_PDF);
		headers.setContentDisposition(ContentDisposition.attachment()
				.filename(safeCompany + "_" + safeCust + "_" + DateUtil.getCurrentDateTime() + ".pdf").build());
		headers.setAccessControlExposeHeaders(List.of("Content-Disposition"));
		return org.springframework.http.ResponseEntity.ok().headers(headers).body(templateData.get("PDF_DATA"));
	}

	@RequestMapping(value = "/v1/getActiveClients", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<ClientMasterResponseDTO> getActiveClientInformation(@RequestHeader String userCode,
			@RequestHeader String token, @RequestHeader(required = false, defaultValue = "en") String userLanguage,
			@RequestHeader(required = false, defaultValue = "WEB") String sourceSystem) {
		log.info("Received /client/getActiveClients request for UserCode: {}, UserLanguage: {}, SourceSystem: {}",
				userCode, userLanguage, sourceSystem);

		List<ClientMasterResponseDTO> activeClients = clientInformationImpl.getActiveClient(token, userCode);
		ClientMasterResponseDTO activeClient = activeClients.stream().filter(Objects::nonNull).findFirst()
				.filter(Objects::nonNull).get();

		return ResponseEntity.success("Client data Fetch SuccessFully", activeClient);
	}

}
