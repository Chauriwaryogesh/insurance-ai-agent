package com.insurance.agent.mcp.tools;

import java.util.Collections;
import java.util.List;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import com.insurance.agent.mcp.enums.ToolDomain;
import com.insurance.agent.mcp.logger.McpTokenSizeLogger;
import com.insurance.agent.mcp.model.PolicyDTO;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyAuditAndReferences;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyCoreDetails;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyDatesAndTenure;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyDirectoryItem;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyFinancialSummary;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyInstallmentProgress;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyPremiumDueInfo;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyRiskAndFlags;
import com.insurance.agent.mcp.service.PolicyService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PolicyCoreTool implements AiAgentTools {

	private final PolicyService policyService;
	private final McpTokenSizeLogger tokenLogger;

	@Override
	public ToolDomain getDomain() {
		return ToolDomain.POLICY_CORE;
	}

	@Tool(name = "searchPoliciesSummary", description = "Search policy list by customerNumber, policyNumber, bank, or beneficiary.")
	public List<PolicyDirectoryItem> searchPoliciesSummary(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Bank account number", required = false) String bankAccountNumber,
			@ToolParam(description = "Beneficiary number", required = false) String beneficiaryNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPolicies(policyNumber, customerNumber, bankAccountNumber, beneficiaryNumber, context);
		List<PolicyDirectoryItem> result = raw.stream()
				.map(p -> new PolicyDirectoryItem(p.getPolicyNumber(), p.getPolicyName(), p.getProductCode(),
						p.getPolicyType(), p.getPolicyStatus(), p.getDisplayPolicyStatus(), p.getCustomerNumber()))
				.toList();
		return tokenLogger.logAndReturn("searchPoliciesSummary", start, raw, result);
	}

	@Tool(name = "getPolicyCoreDetails", description = "Get policy name, type, status, company, channel, and holder info.")
	public List<PolicyCoreDetails> getPolicyCoreDetails(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPolicies(policyNumber, customerNumber, null, null, context);
		List<PolicyCoreDetails> result = raw.stream()
				.map(p -> new PolicyCoreDetails(p.getPolicyNumber(), p.getPolicyName(), p.getProductCode(),
						p.getPolicyType(), p.getPolicyStatus(), p.getDisplayPolicyStatus(), p.getPolicyCompany(),
						p.getPolicyChannel(), p.getCustomerNumber(), p.getCustomerName(), p.getCustomerEmail()))
				.toList();
		return tokenLogger.logAndReturn("getPolicyCoreDetails", start, raw, result);
	}

	@Tool(name = "getPolicyDatesAndTenure", description = "Get policy issue, start, end, maturity, lapse dates, and tenure.")
	public List<PolicyDatesAndTenure> getPolicyDatesAndTenure(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPolicies(policyNumber, customerNumber, null, null, context);
		List<PolicyDatesAndTenure> result = raw.stream()
				.map(p -> new PolicyDatesAndTenure(p.getPolicyNumber(), p.getPolicyIssueDate(), p.getPolicyStartDate(),
						p.getPolicyEndDate(), p.getMaturityDate(), p.getLastLapseDate(), p.getPolicyTenureYears(),
						p.getPolicyTenureMonths(), p.getRemainingPolicyDays(), p.getPolicyExpired()))
				.toList();
		return tokenLogger.logAndReturn("getPolicyDatesAndTenure", start, raw, result);
	}

	@Tool(name = "getPolicyRiskAndFlags", description = "Get policy smoker, FCU, KYC, claimRegistered, and surrenderRegistered flags.")
	public List<PolicyRiskAndFlags> getPolicyRiskAndFlags(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPolicies(policyNumber, customerNumber, null, null, context);
		List<PolicyRiskAndFlags> result = raw.stream()
				.map(p -> new PolicyRiskAndFlags(p.getPolicyNumber(), p.getPolicyStatus(), p.getSmokerStatus(),
						p.getFcuStatus(), p.getKycStatus(), p.getClaimRegistered(), p.getSurrenderRegistered(),
						p.getDeletedFlag(), p.getMessage()))
				.toList();
		return tokenLogger.logAndReturn("getPolicyRiskAndFlags", start, raw, result);
	}

	@Tool(name = "getPolicyFinancialSummary", description = "Get sum assured, policy value, total, paid, and unpaid premium.")
	public List<PolicyFinancialSummary> getPolicyFinancialSummary(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPolicies(policyNumber, customerNumber, null, null, context);
		List<PolicyFinancialSummary> result = raw.stream()
				.map(p -> new PolicyFinancialSummary(p.getPolicyNumber(), p.getCurrencyCode(), p.getTotalPolicyValue(),
						p.getSumAssured(), p.getTotalPremiumAmount(), p.getPaidAmount(), p.getUnpaidAmount(),
						p.getRemainingPremiumAmount()))
				.toList();
		return tokenLogger.logAndReturn("getPolicyFinancialSummary", start, raw, result);
	}

	@Tool(name = "getPolicyInstallmentProgress", description = "Get installment frequency, amount, total, paid, and unpaid counts.")
	public List<PolicyInstallmentProgress> getPolicyInstallmentProgress(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPolicies(policyNumber, customerNumber, null, null, context);
		List<PolicyInstallmentProgress> result = raw.stream()
				.map(p -> new PolicyInstallmentProgress(p.getPolicyNumber(), p.getPaymentFrequency(),
						p.getPaymentCycleLabel(), p.getInstallmentAmount(), p.getTotalInstallments(),
						p.getPaidInstallments(), p.getUnpaidInstallments()))
				.toList();
		return tokenLogger.logAndReturn("getPolicyInstallmentProgress", start, raw, result);
	}

	@Tool(name = "getPolicyPremiumDueAndAutoDebit", description = "Get premium due dates, grace period, auto-debit, and overdue flag.")
	public List<PolicyPremiumDueInfo> getPolicyPremiumDueAndAutoDebit(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPolicies(policyNumber, customerNumber, null, null, context);
		List<PolicyPremiumDueInfo> result = raw.stream()
				.map(p -> new PolicyPremiumDueInfo(p.getPolicyNumber(), p.getFirstPremiumDueDate(),
						p.getLastPremiumDueDate(), p.getGracePeriodDays(), p.getAutoDebitEnabled(),
						p.getPremiumOverdue()))
				.toList();
		return tokenLogger.logAndReturn("getPolicyPremiumDueAndAutoDebit", start, raw, result);
	}

	@Tool(name = "getPolicyAuditAndReferences", description = "Get policy audit trail and linked claim/surrender/complaint/workitem IDs.")
	public List<PolicyAuditAndReferences> getPolicyAuditAndReferences(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPolicies(policyNumber, customerNumber, null, null, context);
		List<PolicyAuditAndReferences> result = raw.stream()
				.map(p -> new PolicyAuditAndReferences(p.getPolicyNumber(), p.getPolicyRequestNumber(),
						p.getPolicyRaisedContext(), p.getCreatedBy(), p.getCreatedDate(), p.getUpdatedBy(),
						p.getUpdatedDate(), p.getWorkitemDetails(), p.getClaimDetails(), p.getSurrednerDetails(),
						p.getComplantDetails()))
				.toList();
		return tokenLogger.logAndReturn("getPolicyAuditAndReferences", start, raw, result);
	}

	private List<PolicyDTO> fetchPolicies(String policyNumber, String customerNumber, String bankAccountNumber,
			String beneficiaryNumber, ToolContext context) {
		String token = context != null ? (String) context.getContext().get("token") : null;
		String userCode = context != null ? (String) context.getContext().get("userCode") : null;
		List<PolicyDTO> result = policyService.searchPolicy(sanitize(policyNumber), "N", "N", sanitize(customerNumber),
				sanitize(bankAccountNumber), sanitize(beneficiaryNumber), 0, 10, null, null, token, userCode);
		return result == null ? Collections.emptyList() : result;
	}

	private String sanitize(String v) {
		if (v == null) return null;
		String t = v.trim();
		return (t.isEmpty() || "null".equalsIgnoreCase(t)) ? null : t;
	}
}