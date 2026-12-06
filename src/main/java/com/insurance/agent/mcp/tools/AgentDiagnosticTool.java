package com.insurance.agent.mcp.tools;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import com.insurance.agent.mcp.enums.ToolDomain;
import com.insurance.agent.mcp.logger.McpTokenSizeLogger;
import com.insurance.agent.mcp.model.AgentDiagnosticModels.ClaimSurrenderEligibility;
import com.insurance.agent.mcp.model.AgentDiagnosticModels.PolicyHealthDiagnosis;
import com.insurance.agent.mcp.model.BankDTO;
import com.insurance.agent.mcp.model.CustomerDTO;
import com.insurance.agent.mcp.model.KycVerificationResponseDTO;
import com.insurance.agent.mcp.model.PaymentAttemptDTO;
import com.insurance.agent.mcp.model.PaymentDetailsDTO;
import com.insurance.agent.mcp.model.PaymentsDTO;
import com.insurance.agent.mcp.model.PolicyDTO;
import com.insurance.agent.mcp.service.CustomerService;
import com.insurance.agent.mcp.service.PaymentService;
import com.insurance.agent.mcp.service.PaymentService.PaymentSearchCriteria;
import com.insurance.agent.mcp.service.PolicyService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Phase 2 Composite Read-Only Diagnostic Agent Tools (2 tools only = ~150
 * schema tokens). Cross-checks Policy, Bank, Customer KYC, and Payments in Java
 * so Gemini gets a pre-analyzed ~150-token diagnostic report in a single turn.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AgentDiagnosticTool implements AiAgentTools {

	private final PolicyService policyService;
	private final CustomerService customerService;
	private final PaymentService paymentService;
	private final McpTokenSizeLogger tokenLogger;

	@Override
	public ToolDomain getDomain() {
		return ToolDomain.DIAGNOSTIC;
	}

	@Tool(name = "diagnosePolicyHealth", description = "Run a full health check across policy status, overdue payments, failed attempts, bank verification, and KYC to detect risks and recommend actions.")
	public List<PolicyHealthDiagnosis> diagnosePolicyHealth(
			@ToolParam(description = "Optional policy number", required = false) String policyNumber,
			@ToolParam(description = "Optional customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		String token = ctx(context, "token");
		String userCode = ctx(context, "userCode");

		List<PolicyDTO> policies = safeList(policyService.searchPolicy(sanitize(policyNumber), "Y", "N",
				sanitize(customerNumber), null, null, 0, 10, null, null, token, userCode));

		String customerKycStatus = resolveCustomerKycStatus(customerNumber, token, userCode);
		List<PolicyHealthDiagnosis> results = new ArrayList<>();

		for (PolicyDTO policy : policies) {
			String polNo = policy.getPolicyNumber();
			String custNo = hasText(policy.getCustomerNumber()) ? policy.getCustomerNumber() : sanitize(customerNumber);
			String kycStatus = hasText(policy.getKycStatus()) ? policy.getKycStatus() : customerKycStatus;

			BankDTO defaultBank = resolveDefaultBank(policy.getBankAccounts());
			String bankStatus = defaultBank != null
					? firstNonBlank(defaultBank.getVerificationStatus(), defaultBank.getKycStatus())
					: "MISSING";

			List<PaymentDetailsDTO> paymentDetails = fetchPaymentDetails(polNo, custNo, token, userCode);

			int overdueCount = 0;
			BigDecimal totalLateFees = BigDecimal.ZERO;
			int failedAttempts = 0;
			String lastFailureReason = null;

			for (PaymentDetailsDTO d : paymentDetails) {
				if ((d.getLateDays() != null && d.getLateDays() > 0)
						|| (d.getLateFeeAmount() != null && d.getLateFeeAmount().compareTo(BigDecimal.ZERO) > 0)
						|| containsAny(d.getPaymentStatus(), "OVERDUE", "LATE")) {
					overdueCount++;
				}
				if (d.getLateFeeAmount() != null) {
					totalLateFees = totalLateFees.add(d.getLateFeeAmount());
				}
				for (PaymentAttemptDTO a : safeList(d.getPaymentAttempts())) {
					if (hasText(a.getFailureReason()) || hasText(a.getFailureCode())
							|| containsAny(a.getAttemptStatus(), "FAIL", "REVERS", "DECLIN", "REJECT", "BOUNCE")) {
						failedAttempts++;
						lastFailureReason = firstNonBlank(a.getFailureReason(), a.getGatewayResponseMessage());
					}
				}
			}

			List<String> risks = new ArrayList<>();
			List<String> actions = new ArrayList<>();

			if (Boolean.TRUE.equals(policy.getPolicyExpired())) {
				risks.add("Policy has expired.");
				actions.add("Check policy revival or renewal options via the customer portal or support.");
			}
			if (Boolean.TRUE.equals(policy.getPremiumOverdue()) || overdueCount > 0) {
				risks.add(
						"Premium is overdue (" + overdueCount + " installment(s), late fees: " + totalLateFees + ").");
				actions.add("Pay overdue installment(s) within the grace period to prevent policy lapse.");
			}
			if (Boolean.FALSE.equals(policy.getAutoDebitEnabled())) {
				risks.add("Auto-debit is disabled.");
				actions.add("Enable auto-debit on your verified bank account to avoid missed due dates.");
			}
			if (!isVerified(kycStatus)) {
				risks.add(
						"Customer KYC is not verified (status: " + (kycStatus != null ? kycStatus : "UNKNOWN") + ").");
				actions.add("Complete KYC verification before filing claims or policy changes.");
			}
			if (!isVerified(bankStatus)) {
				risks.add("Default bank account is not verified (status: " + bankStatus + ").");
				actions.add("Verify your default bank account for smooth auto-debit and payouts.");
			}
			if (failedAttempts > 0) {
				risks.add("Found " + failedAttempts + " failed/reversed payment attempt(s)"
						+ (hasText(lastFailureReason) ? " (last reason: " + lastFailureReason + ")." : "."));
				actions.add("Review the failed payment attempt or try an alternate payment mode.");
			}

			String overallHealth = risks.isEmpty() ? "HEALTHY"
					: (Boolean.TRUE.equals(policy.getPolicyExpired()) || overdueCount > 0 ? "CRITICAL" : "AT_RISK");

			results.add(new PolicyHealthDiagnosis(polNo, custNo, policy.getPolicyStatus(), overallHealth, kycStatus,
					bankStatus, policy.getAutoDebitEnabled(), policy.getPremiumOverdue(), policy.getPolicyExpired(),
					policy.getRemainingPolicyDays(), overdueCount, totalLateFees, failedAttempts, lastFailureReason,
					risks, actions));
		}

		return tokenLogger.logAndReturn("diagnosePolicyHealth", start, policies, results);
	}

	@Tool(name = "checkClaimOrSurrenderEligibility", description = "Check whether a policy is eligible for claim or surrender by cross-checking policy status, KYC, bank verification, and existing flags.")
	public List<ClaimSurrenderEligibility> checkClaimOrSurrenderEligibility(
			@ToolParam(description = "Optional policy number", required = false) String policyNumber,
			@ToolParam(description = "Optional customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		String token = ctx(context, "token");
		String userCode = ctx(context, "userCode");

		List<PolicyDTO> policies = safeList(policyService.searchPolicy(sanitize(policyNumber), "Y", "N",
				sanitize(customerNumber), null, null, 0, 10, null, null, token, userCode));

		String customerKycStatus = resolveCustomerKycStatus(customerNumber, token, userCode);
		List<ClaimSurrenderEligibility> results = new ArrayList<>();

		for (PolicyDTO policy : policies) {
			String kycStatus = hasText(policy.getKycStatus()) ? policy.getKycStatus() : customerKycStatus;
			boolean kycVerified = isVerified(kycStatus);

			BankDTO defaultBank = resolveDefaultBank(policy.getBankAccounts());
			String bankStatus = defaultBank != null
					? firstNonBlank(defaultBank.getVerificationStatus(), defaultBank.getKycStatus())
					: "MISSING";
			boolean bankVerified = isVerified(bankStatus);

			boolean claimRegistered = Boolean.TRUE.equals(policy.getClaimRegistered());
			boolean surrenderRegistered = Boolean.TRUE.equals(policy.getSurrenderRegistered());
			boolean expired = Boolean.TRUE.equals(policy.getPolicyExpired());

			List<String> blockers = new ArrayList<>();
			List<String> nextSteps = new ArrayList<>();

			if (expired) {
				blockers.add("Policy is marked expired.");
			}
			if (!kycVerified) {
				blockers.add(
						"KYC is not verified (current status: " + (kycStatus != null ? kycStatus : "UNKNOWN") + ").");
				nextSteps.add("Complete KYC verification first.");
			}
			if (!bankVerified) {
				blockers.add("Default payout bank account is not verified (status: " + bankStatus + ").");
				nextSteps.add("Add and verify a default bank account for payout credit.");
			}
			if (claimRegistered) {
				blockers.add("A claim is already registered on this policy.");
			}
			if (surrenderRegistered) {
				blockers.add("A surrender request is already registered on this policy.");
			}
			if (blockers.isEmpty()) {
				nextSteps.add(
						"All pre-checks passed. Submit your claim or surrender request through the customer portal.");
			}

			boolean eligibleForClaim = !expired && kycVerified && bankVerified && !claimRegistered
					&& !surrenderRegistered;
			boolean eligibleForSurrender = !expired && kycVerified && bankVerified && !surrenderRegistered
					&& !claimRegistered;

			results.add(new ClaimSurrenderEligibility(policy.getPolicyNumber(),
					hasText(policy.getCustomerNumber()) ? policy.getCustomerNumber() : sanitize(customerNumber),
					policy.getPolicyStatus(), eligibleForClaim, eligibleForSurrender, kycVerified, bankVerified,
					claimRegistered, surrenderRegistered, blockers, nextSteps));
		}

		return tokenLogger.logAndReturn("checkClaimOrSurrenderEligibility", start, policies, results);
	}

	private String resolveCustomerKycStatus(String customerNumber, String token, String userCode) {
		if (!hasText(customerNumber))
			return null;
		try {
			List<CustomerDTO> customers = safeList(
					customerService.searchCustomer(sanitize(customerNumber), null, null, null, token, userCode));
			if (customers.isEmpty())
				return null;
			List<KycVerificationResponseDTO> docs = safeList(customers.get(0).getKycDocument());
			if (docs.isEmpty())
				return "UNVERIFIED";
			KycVerificationResponseDTO first = docs.get(0);
			return first.getKycStatus() != null ? first.getKycStatus().name()
					: (first.getStatus() != null ? first.getStatus().name() : "UNVERIFIED");
		} catch (Exception e) {
			log.warn("[DIAGNOSTIC-TOOL] Could not fetch customer KYC status: {}", e.getMessage());
			return null;
		}
	}

	private List<PaymentDetailsDTO> fetchPaymentDetails(String policyNumber, String customerNumber, String token,
			String userCode) {
		try {
			List<PolicyDTO> paymentPolicies = safeList(paymentService.getPaymentsDetails(PaymentSearchCriteria.builder()
					.policyNumber(sanitize(policyNumber)).customerNumber(sanitize(customerNumber)).build(), token,
					userCode));
			List<PaymentDetailsDTO> details = new ArrayList<>();
			for (PolicyDTO p : paymentPolicies) {
				for (PaymentsDTO plan : safeList(p.getPayments())) {
					details.addAll(safeList(plan.getPaymentDetails()));
				}
			}
			return details;
		} catch (Exception e) {
			log.warn("[DIAGNOSTIC-TOOL] Could not fetch payment details for policy={}: {}", policyNumber,
					e.getMessage());
			return Collections.emptyList();
		}
	}

	private BankDTO resolveDefaultBank(List<BankDTO> banks) {
		List<BankDTO> safe = safeList(banks);
		return safe.stream().filter(b -> Boolean.TRUE.equals(b.getDefaultAccount())).findFirst()
				.orElse(safe.isEmpty() ? null : safe.get(0));
	}

	private boolean isVerified(String status) {
		return hasText(status) && status.trim().equalsIgnoreCase("VERIFIED");
	}

	private boolean containsAny(String value, String... keywords) {
		if (!hasText(value))
			return false;
		String upper = value.toUpperCase();
		for (String kw : keywords) {
			if (upper.contains(kw))
				return true;
		}
		return false;
	}

	private String ctx(ToolContext context, String key) {
		return context != null ? (String) context.getContext().get(key) : null;
	}

	private String firstNonBlank(String a, String b) {
		return hasText(a) ? a : b;
	}

	private String sanitize(String v) {
		if (v == null)
			return null;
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