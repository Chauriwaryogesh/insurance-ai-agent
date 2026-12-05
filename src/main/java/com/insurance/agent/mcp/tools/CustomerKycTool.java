package com.insurance.agent.mcp.tools;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import com.insurance.agent.mcp.enums.ToolDomain;
import com.insurance.agent.mcp.logger.McpTokenSizeLogger;
import com.insurance.agent.mcp.model.CustomerDTO;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerKycAiAuditInfo;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerKycBankInfo;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerKycCounts;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerKycDecisionInfo;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerKycDocumentsInfo;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerKycIdentityInfo;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerKycSnapshotInfo;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerKycStatusSummary;
import com.insurance.agent.mcp.model.CustomerModelDTO.KycAiAuditItem;
import com.insurance.agent.mcp.model.CustomerModelDTO.KycBankItem;
import com.insurance.agent.mcp.model.CustomerModelDTO.KycCustomerSnapshotItem;
import com.insurance.agent.mcp.model.CustomerModelDTO.KycDecisionItem;
import com.insurance.agent.mcp.model.CustomerModelDTO.KycDocumentMeta;
import com.insurance.agent.mcp.model.CustomerModelDTO.KycIdentityItem;
import com.insurance.agent.mcp.model.CustomerModelDTO.KycVerificationBrief;
import com.insurance.agent.mcp.model.KycVerificationResponseDTO;
import com.insurance.agent.mcp.service.CustomerService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerKycTool implements AiAgentTools {

	private final CustomerService customerService;
	private final McpTokenSizeLogger tokenLogger;

	@Override
	public ToolDomain getDomain() {
		return ToolDomain.CUSTOMER_KYC;
	}

	@Tool(name = "getCustomerKycStatusSummary", description = "Get overall KYC status, caseId, and verification briefs.")
	public List<CustomerKycStatusSummary> getCustomerKycStatusSummary(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerKycStatusSummary> result = raw.stream().map(c -> {
			List<KycVerificationResponseDTO> docs = safeList(c.getKycDocument());
			KycVerificationResponseDTO first = docs.isEmpty() ? null : docs.get(0);
			List<KycVerificationBrief> briefs = docs.stream()
					.map(d -> new KycVerificationBrief(d.getKycVerificationId(), d.getPolicyNumber(),
							d.getVerificationScope(), d.getVerificationMode(), d.getStatus(), d.getAttemptNumber()))
					.toList();
			return new CustomerKycStatusSummary(c.getCustomerNumber(),
					c.getKycCaseId() != null ? c.getKycCaseId() : (first != null ? first.getKycCaseId() : null),
					first != null ? first.getKycStatus() : null, first != null ? first.getVerificationDate() : null,
					docs.size(), briefs);
		}).toList();
		return tokenLogger.logAndReturn("getCustomerKycStatusSummary", start, raw, result);
	}

	@Tool(name = "getCustomerKycCounts", description = "Get KYC verification counts: total, verified, unverified, rejected.")
	public List<CustomerKycCounts> getCustomerKycCounts(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerKycCounts> result = raw.stream().map(c -> {
			List<KycVerificationResponseDTO> docs = safeList(c.getKycDocument());
			long verified = docs.stream().filter(d -> d.getStatus() != null && "VERIFIED".equalsIgnoreCase(d.getStatus().name())).count();
			long unverified = docs.stream().filter(d -> d.getStatus() != null && "UNVERIFIED".equalsIgnoreCase(d.getStatus().name())).count();
			long rejected = docs.stream().filter(d -> d.getStatus() != null && "REJECTED".equalsIgnoreCase(d.getStatus().name())).count();
			return new CustomerKycCounts(c.getCustomerNumber(), docs.size(), verified, unverified, rejected);
		}).toList();
		return tokenLogger.logAndReturn("getCustomerKycCounts", start, raw, result);
	}

	@Tool(name = "getCustomerKycDocumentsMetadata", description = "Get uploaded KYC document metadata (no binary bytes).")
	public List<CustomerKycDocumentsInfo> getCustomerKycDocumentsMetadata(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerKycDocumentsInfo> result = raw.stream()
				.map(c -> new CustomerKycDocumentsInfo(c.getCustomerNumber(), safeList(c.getKycDocument()).stream()
						.map(d -> new KycDocumentMeta(d.getKycVerificationId(), d.getDocumentId(), d.getDocumentType(),
								d.getFileName(), d.getContentType(), d.getFileSize(), d.getDocumentHash(),
								d.getDocumentContent() != null && d.getDocumentContent().length > 0))
						.toList()))
				.toList();
		return tokenLogger.logAndReturn("getCustomerKycDocumentsMetadata", start, raw, result);
	}

	@Tool(name = "getCustomerKycDecisionAndReasons", description = "Get KYC approval/rejection reasons and reviewer details.")
	public List<CustomerKycDecisionInfo> getCustomerKycDecisionAndReasons(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerKycDecisionInfo> result = raw.stream()
				.map(c -> new CustomerKycDecisionInfo(c.getCustomerNumber(), safeList(c.getKycDocument()).stream()
						.map(d -> new KycDecisionItem(d.getKycVerificationId(), d.getVerificationScope(), d.getStatus(),
								d.getFinalReasonCode(), d.getFinalReason(), d.getDecidedByType(), d.getDecidedBy(),
								d.getCompletedDate()))
						.toList()))
				.toList();
		return tokenLogger.logAndReturn("getCustomerKycDecisionAndReasons", start, raw, result);
	}

	@Tool(name = "getCustomerKycIdentityNumbers", description = "Get Aadhaar, PAN, and Driving License numbers from KYC.")
	public List<CustomerKycIdentityInfo> getCustomerKycIdentityNumbers(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerKycIdentityInfo> result = raw.stream()
				.map(c -> new CustomerKycIdentityInfo(c.getCustomerNumber(), safeList(c.getKycDocument()).stream()
						.filter(d -> d.getDocumentType() != null || hasText(d.getAadhaarNumber()) || hasText(d.getPanNumber())
								|| hasText(d.getDrivingLicenseNumber()))
						.map(d -> new KycIdentityItem(d.getKycVerificationId(), d.getDocumentType(), d.getStatus(),
								d.getAadhaarNumber(), d.getPanNumber(), d.getDrivingLicenseNumber()))
						.toList()))
				.toList();
		return tokenLogger.logAndReturn("getCustomerKycIdentityNumbers", start, raw, result);
	}

	@Tool(name = "getCustomerKycBankDetails", description = "Get bank details verified under customer KYC.")
	public List<CustomerKycBankInfo> getCustomerKycBankDetails(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerKycBankInfo> result = raw.stream()
				.map(c -> new CustomerKycBankInfo(c.getCustomerNumber(), safeList(c.getKycDocument()).stream()
						.filter(d -> hasText(d.getBankAccountNumber()) || hasText(d.getBankIfscCode())
								|| hasText(d.getBankName()))
						.map(d -> new KycBankItem(d.getKycVerificationId(), d.getStatus(), d.getBankAccountNumber(),
								d.getBankIfscCode(), d.getBankAccountHolderName(), d.getBankName()))
						.toList()))
				.toList();
		return tokenLogger.logAndReturn("getCustomerKycBankDetails", start, raw, result);
	}

	@Tool(name = "getCustomerKycSnapshot", description = "Get customer profile snapshot captured inside KYC documents.")
	public List<CustomerKycSnapshotInfo> getCustomerKycSnapshot(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerKycSnapshotInfo> result = raw.stream()
				.map(c -> new CustomerKycSnapshotInfo(c.getCustomerNumber(), safeList(c.getKycDocument()).stream()
						.map(d -> new KycCustomerSnapshotItem(d.getKycVerificationId(), d.getName(), d.getDateOfBirth(),
								d.getGender(), d.getAddress(), d.getMobileNumber()))
						.toList()))
				.toList();
		return tokenLogger.logAndReturn("getCustomerKycSnapshot", start, raw, result);
	}

	@Tool(name = "getCustomerKycAiAuditAndTimeline", description = "Get KYC AI engine confidence score and verification dates.")
	public List<CustomerKycAiAuditInfo> getCustomerKycAiAuditAndTimeline(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerKycAiAuditInfo> result = raw.stream()
				.map(c -> new CustomerKycAiAuditInfo(c.getCustomerNumber(), safeList(c.getKycDocument()).stream()
						.map(d -> new KycAiAuditItem(d.getKycVerificationId(), d.getVerificationEngine(),
								d.getModelName(), d.getEngineVersion(), d.getAiConfidenceScore(), d.getAiRequestId(),
								d.getRequestedDate(), d.getCompletedDate(), d.getCreatedDate(), d.getUpdatedDate()))
						.toList()))
				.toList();
		return tokenLogger.logAndReturn("getCustomerKycAiAuditAndTimeline", start, raw, result);
	}

	private List<CustomerDTO> fetchByCustomerNumber(String customerNumber, ToolContext context) {
		String token = context != null ? (String) context.getContext().get("token") : null;
		String userCode = context != null ? (String) context.getContext().get("userCode") : null;
		List<CustomerDTO> result = customerService.searchCustomer(sanitize(customerNumber), null, null, null, token, userCode);
		return result == null ? Collections.emptyList() : result;
	}

	private String sanitize(String v) {
		if (v == null) return null;
		String t = v.trim();
		return (t.isEmpty() || "null".equalsIgnoreCase(t)) ? null : t;
	}

	private boolean hasText(String v) {
		return v != null && !v.trim().isEmpty();
	}

	private <T> List<T> safeList(List<T> list) {
		return list == null ? Collections.emptyList() : list.stream().filter(Objects::nonNull).toList();
	}
}