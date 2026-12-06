package com.insurance.agent.mcp.model;

import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

/**
 * Compact Java 21 projection records for composite Agent Diagnostic tools.
 * Combines Policy, Bank, KYC, and Payment signals into ~150 tokens so Gemini
 * can reason like a full agent in a single round-trip.
 */
public final class AgentDiagnosticModels {

	private AgentDiagnosticModels() {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyHealthDiagnosis(
			String policyNumber,
			String customerNumber,
			String policyStatus,
			String overallHealth,
			String kycStatus,
			String defaultBankStatus,
			Boolean autoDebitEnabled,
			Boolean premiumOverdue,
			Boolean policyExpired,
			Integer remainingPolicyDays,
			int overdueInstallmentCount,
			BigDecimal totalLateFees,
			int failedAttemptCount,
			String lastFailureReason,
			List<String> risks,
			List<String> recommendedActions) {
	}

	@JsonInclude(Include.NON_NULL)
	public record ClaimSurrenderEligibility(
			String policyNumber,
			String customerNumber,
			String policyStatus,
			boolean eligibleForClaim,
			boolean eligibleForSurrender,
			boolean kycVerified,
			boolean defaultBankVerified,
			boolean claimAlreadyRegistered,
			boolean surrenderAlreadyRegistered,
			List<String> blockers,
			List<String> nextSteps) {
	}
}