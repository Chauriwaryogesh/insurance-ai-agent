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
import com.insurance.agent.mcp.model.BankDTO;
import com.insurance.agent.mcp.model.PolicyDTO;
import com.insurance.agent.mcp.model.PolicyProjectionModels.BankAccountBrief;
import com.insurance.agent.mcp.model.PolicyProjectionModels.BankDebitAndCreditEntry;
import com.insurance.agent.mcp.model.PolicyProjectionModels.BankVerificationEntry;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyBankAccountsInfo;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyBankDebitAndCreditInfo;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyBankVerificationInfo;
import com.insurance.agent.mcp.model.PolicyProjectionModels.PolicyDefaultBankInfo;
import com.insurance.agent.mcp.service.PolicyService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PolicyBankTool implements AiAgentTools {

	private final PolicyService policyService;
	private final McpTokenSizeLogger tokenLogger;

	@Override
	public ToolDomain getDomain() {
		return ToolDomain.POLICY_BANK;
	}

	@Tool(name = "getPolicyDefaultBankAccount", description = "Get default masked bank account linked to a policy.")
	public List<PolicyDefaultBankInfo> getPolicyDefaultBankAccount(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPoliciesWithBank(policyNumber, customerNumber, context);
		List<PolicyDefaultBankInfo> result = raw.stream().map(p -> {
			List<BankDTO> banks = safeList(p.getBankAccounts());
			BankDTO def = banks.stream().filter(b -> Boolean.TRUE.equals(b.getDefaultAccount())).findFirst()
					.orElse(banks.isEmpty() ? null : banks.get(0));
			return new PolicyDefaultBankInfo(p.getPolicyNumber(), def == null ? null : toBankBrief(def));
		}).toList();
		return tokenLogger.logAndReturn("getPolicyDefaultBankAccount", start, raw, result);
	}

	@Tool(name = "getPolicyAllBankAccounts", description = "Get all masked bank accounts linked to a policy.")
	public List<PolicyBankAccountsInfo> getPolicyAllBankAccounts(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPoliciesWithBank(policyNumber, customerNumber, context);
		List<PolicyBankAccountsInfo> result = raw.stream().map(p -> new PolicyBankAccountsInfo(p.getPolicyNumber(),
				safeList(p.getBankAccounts()).stream().map(this::toBankBrief).toList())).toList();
		return tokenLogger.logAndReturn("getPolicyAllBankAccounts", start, raw, result);
	}

	@Tool(name = "getPolicyBankVerificationStatus", description = "Get policy bank KYC verification status and attempts.")
	public List<PolicyBankVerificationInfo> getPolicyBankVerificationStatus(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPoliciesWithBank(policyNumber, customerNumber, context);
		List<PolicyBankVerificationInfo> result = raw.stream()
				.map(p -> new PolicyBankVerificationInfo(p.getPolicyNumber(), safeList(p.getBankAccounts()).stream()
						.map(b -> new BankVerificationEntry(b.getBankId(), safeMaskedAccount(b), b.getBankName(),
								b.getKycStatus(), b.getVerificationReferenceId(), b.getVerificationStatus(),
								b.getVerificationAttempts(), b.getLastVerifiedDate(), b.getUiVerificationMessage()))
						.toList()))
				.toList();
		return tokenLogger.logAndReturn("getPolicyBankVerificationStatus", start, raw, result);
	}

	@Tool(name = "getPolicyBankDebitAndCreditInfo", description = "Get bank debit eligibility, last debit date, and credit score.")
	public List<PolicyBankDebitAndCreditInfo> getPolicyBankDebitAndCreditInfo(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPoliciesWithBank(policyNumber, customerNumber, context);
		List<PolicyBankDebitAndCreditInfo> result = raw.stream()
				.map(p -> new PolicyBankDebitAndCreditInfo(p.getPolicyNumber(), safeList(p.getBankAccounts()).stream()
						.map(b -> new BankDebitAndCreditEntry(b.getBankId(), safeMaskedAccount(b), b.getBankName(),
								b.getPaymentMode(), b.getEligibleForDebit(), b.getLastDebitDate(), b.getCreditScore(),
								b.getCreditAgency(), b.getCreditReportStatus(), b.getCreditReportReferenceId()))
						.toList()))
				.toList();
		return tokenLogger.logAndReturn("getPolicyBankDebitAndCreditInfo", start, raw, result);
	}

	private List<PolicyDTO> fetchPoliciesWithBank(String policyNumber, String customerNumber, ToolContext context) {
		String token = context != null ? (String) context.getContext().get("token") : null;
		String userCode = context != null ? (String) context.getContext().get("userCode") : null;
		List<PolicyDTO> result = policyService.searchPolicy(sanitize(policyNumber), "Y", "N", sanitize(customerNumber),
				null, null, 0, 10, null, null, token, userCode);
		return result == null ? Collections.emptyList() : result;
	}

	private BankAccountBrief toBankBrief(BankDTO b) {
		return new BankAccountBrief(b.getBankId(), safeMaskedAccount(b), b.getAccountHolderName(), b.getBankName(),
				b.getIfscCode(), b.getAccountType(), b.getDefaultAccount(), b.getPaymentMode(), b.getStatus(),
				b.getEligibleForDebit());
	}

	private String safeMaskedAccount(BankDTO b) {
		if (hasText(b.getMaskedAccountNumber())) return b.getMaskedAccountNumber();
		String raw = b.getBankAccountNumber();
		if (!hasText(raw)) return null;
		String t = raw.trim();
		return t.length() <= 4 ? "XXXX" : "X".repeat(t.length() - 4) + t.substring(t.length() - 4);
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