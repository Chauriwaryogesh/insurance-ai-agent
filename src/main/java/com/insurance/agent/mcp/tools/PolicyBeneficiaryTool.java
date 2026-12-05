package com.insurance.agent.mcp.tools;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import com.insurance.agent.mcp.enums.ToolDomain;
import com.insurance.agent.mcp.logger.McpTokenSizeLogger;
import com.insurance.agent.mcp.model.BeneficiaryDTO;
import com.insurance.agent.mcp.model.PolicyDTO;
import com.insurance.agent.mcp.model.PolicyProjectionModels.BeneficiaryAllocationEntry;
import com.insurance.agent.mcp.model.PolicyProjectionModels.BeneficiaryAuditEntry;
import com.insurance.agent.mcp.model.PolicyProjectionModels.BeneficiaryBrief;
import com.insurance.agent.mcp.model.PolicyProjectionModels.BeneficiaryIdentityEntry;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyBeneficiariesInfo;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyBeneficiaryAllocationInfo;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyBeneficiaryAuditInfo;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyBeneficiaryIdentityInfo;
import com.insurance.agent.mcp.service.PolicyService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PolicyBeneficiaryTool implements AiAgentTools {

	private final PolicyService policyService;
	private final McpTokenSizeLogger tokenLogger;

	@Override
	public ToolDomain getDomain() {
		return ToolDomain.POLICY_BENEFICIARY;
	}

	@Tool(name = "getPolicyBeneficiariesSummary", description = "Get policy beneficiaries/nominees, relationship, and status.")
	public List<PolicyBeneficiariesInfo> getPolicyBeneficiariesSummary(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPoliciesWithBeneficiaries(policyNumber, customerNumber, context);
		List<PolicyBeneficiariesInfo> result = raw.stream()
				.map(p -> new PolicyBeneficiariesInfo(p.getPolicyNumber(),
						safeList(p.getBeneficiaries()).stream()
								.map(bf -> new BeneficiaryBrief(bf.getBeneficiaryId(), bf.getBeneficiaryName(),
										bf.getRelationship(), bf.getAllocationPercentage(), bf.getBeneficiaryStatus()))
								.toList()))
				.toList();
		return tokenLogger.logAndReturn("getPolicyBeneficiariesSummary", start, raw, result);
	}

	@Tool(name = "getPolicyBeneficiaryAllocation", description = "Get beneficiary share allocation percentages and total share.")
	public List<PolicyBeneficiaryAllocationInfo> getPolicyBeneficiaryAllocation(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPoliciesWithBeneficiaries(policyNumber, customerNumber, context);
		List<PolicyBeneficiaryAllocationInfo> result = raw.stream().map(p -> {
			List<BeneficiaryDTO> list = safeList(p.getBeneficiaries());
			BigDecimal totalPct = list.stream().map(BeneficiaryDTO::getAllocationPercentage).filter(Objects::nonNull)
					.reduce(BigDecimal.ZERO, BigDecimal::add);
			List<BeneficiaryAllocationEntry> entries = list.stream()
					.map(bf -> new BeneficiaryAllocationEntry(bf.getBeneficiaryId(), bf.getBeneficiaryName(),
							bf.getRelationship(), bf.getAllocationPercentage(), bf.getBeneficiaryStatus()))
					.toList();
			return new PolicyBeneficiaryAllocationInfo(p.getPolicyNumber(), list.size(), totalPct, entries);
		}).toList();
		return tokenLogger.logAndReturn("getPolicyBeneficiaryAllocation", start, raw, result);
	}

	@Tool(name = "getPolicyBeneficiaryIdentityVerification", description = "Get beneficiary KYC identity verification status and masked ID.")
	public List<PolicyBeneficiaryIdentityInfo> getPolicyBeneficiaryIdentityVerification(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPoliciesWithBeneficiaries(policyNumber, customerNumber, context);
		List<PolicyBeneficiaryIdentityInfo> result = raw.stream()
				.map(p -> new PolicyBeneficiaryIdentityInfo(p.getPolicyNumber(),
						safeList(p.getBeneficiaries()).stream()
								.map(bf -> new BeneficiaryIdentityEntry(bf.getBeneficiaryId(), bf.getBeneficiaryName(),
										bf.getIdentityType(), bf.getIdentityNumber(), bf.getVerificationReferenceId(),
										bf.getIdentityVerificationStatus(), bf.getIdentityVerifiedDate()))
								.toList()))
				.toList();
		return tokenLogger.logAndReturn("getPolicyBeneficiaryIdentityVerification", start, raw, result);
	}

	@Tool(name = "getPolicyBeneficiaryAudit", description = "Get beneficiary created/updated audit dates and deleted flag.")
	public List<PolicyBeneficiaryAuditInfo> getPolicyBeneficiaryAudit(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPoliciesWithBeneficiaries(policyNumber, customerNumber, context);
		List<PolicyBeneficiaryAuditInfo> result = raw.stream()
				.map(p -> new PolicyBeneficiaryAuditInfo(p.getPolicyNumber(), safeList(p.getBeneficiaries()).stream()
						.map(bf -> new BeneficiaryAuditEntry(bf.getBeneficiaryId(), bf.getBeneficiaryName(),
								bf.getBeneficiaryStatus(), bf.getDeletedFlag(), bf.getCreatedBy(), bf.getCreatedDate(),
								bf.getUpdatedBy(), bf.getUpdatedDate(), bf.getMessage()))
						.toList()))
				.toList();
		return tokenLogger.logAndReturn("getPolicyBeneficiaryAudit", start, raw, result);
	}

	private List<PolicyDTO> fetchPoliciesWithBeneficiaries(String policyNumber, String customerNumber, ToolContext context) {
		String token = context != null ? (String) context.getContext().get("token") : null;
		String userCode = context != null ? (String) context.getContext().get("userCode") : null;
		List<PolicyDTO> result = policyService.searchPolicy(sanitize(policyNumber), "N", "Y", sanitize(customerNumber),
				null, null, 0, 10, null, null, token, userCode);
		return result == null ? Collections.emptyList() : result;
	}

	private String sanitize(String v) {
		if (v == null) return null;
		String t = v.trim();
		return (t.isEmpty() || "null".equalsIgnoreCase(t)) ? null : t;
	}

	private <T> List<T> safeList(List<T> list) {
		return list == null ? Collections.emptyList() : list.stream().filter(Objects::nonNull).toList();
	}
}