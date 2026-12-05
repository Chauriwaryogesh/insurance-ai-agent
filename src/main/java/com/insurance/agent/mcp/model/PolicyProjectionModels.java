package com.insurance.agent.mcp.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

/**
 * Lightweight Java 21 record projections for Policy, Bank, and Beneficiary MCP
 * tools. Strictly excludes sensitive card/payment credentials (CVV, card
 * numbers, expiry) and omits PolicyDTO.payments (handled by PaymentTool).
 */
public final class PolicyProjectionModels {

	private PolicyProjectionModels() {
	}

	/* ================= 1. SEARCH & CORE POLICY ================= */

	@JsonInclude(Include.NON_NULL)
	public record PolicyDirectoryItem(String policyNumber, String policyName, String productCode, String policyType,
			String policyStatus, String displayPolicyStatus, String customerNumber) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyCoreDetails(String policyNumber, String policyName, String productCode, String policyType,
			String policyStatus, String displayPolicyStatus, String policyCompany, String policyChannel,
			String customerNumber, String customerName, String customerEmail) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyDatesAndTenure(String policyNumber, LocalDate policyIssueDate, LocalDate policyStartDate,
			LocalDate policyEndDate, LocalDate maturityDate, LocalDate lastLapseDate, Integer policyTenureYears,
			Integer policyTenureMonths, Integer remainingPolicyDays, Boolean policyExpired) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyRiskAndFlags(String policyNumber, String policyStatus, String smokerStatus, String fcuStatus,
			String kycStatus, Boolean claimRegistered, Boolean surrenderRegistered, String deletedFlag,
			String message) {
	}

	/* ================= 2. FINANCIALS & PREMIUM DUE ================= */

	@JsonInclude(Include.NON_NULL)
	public record PolicyFinancialSummary(String policyNumber, String currencyCode, BigDecimal totalPolicyValue,
			BigDecimal sumAssured, BigDecimal totalPremiumAmount, BigDecimal paidAmount, BigDecimal unpaidAmount,
			BigDecimal remainingPremiumAmount) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyInstallmentProgress(String policyNumber, String paymentFrequency, String paymentCycleLabel,
			BigDecimal installmentAmount, Integer totalInstallments, Integer paidInstallments,
			Integer unpaidInstallments) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyPremiumDueInfo(String policyNumber, LocalDate firstPremiumDueDate, LocalDate lastPremiumDueDate,
			Integer gracePeriodDays, Boolean autoDebitEnabled, Boolean premiumOverdue) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyAuditAndReferences(String policyNumber, String policyRequestNumber, String policyRaisedContext,
			String createdBy, LocalDateTime createdDate, String updatedBy, LocalDateTime updatedDate,
			List<String> workitemDetails, List<String> claimDetails, List<String> surrenderDetails,
			List<String> complaintDetails) {
	}

	/* ================= 3. BANK ACCOUNTS (SAFE FIELDS ONLY) ================= */

	@JsonInclude(Include.NON_NULL)
	public record BankAccountBrief(Long bankId, String maskedAccountNumber, String accountHolderName, String bankName,
			String ifscCode, String accountType, Boolean defaultAccount, String paymentMode, String status,
			Boolean eligibleForDebit) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyDefaultBankInfo(String policyNumber, BankAccountBrief defaultBankAccount) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyBankAccountsInfo(String policyNumber, List<BankAccountBrief> bankAccounts) {
	}

	@JsonInclude(Include.NON_NULL)
	public record BankVerificationEntry(Long bankId, String maskedAccountNumber, String bankName, String kycStatus,
			String verificationReferenceId, String verificationStatus, Integer verificationAttempts,
			LocalDateTime lastVerifiedDate, String uiVerificationMessage) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyBankVerificationInfo(String policyNumber, List<BankVerificationEntry> verifications) {
	}

	@JsonInclude(Include.NON_NULL)
	public record BankDebitAndCreditEntry(Long bankId, String maskedAccountNumber, String bankName, String paymentMode,
			Boolean eligibleForDebit, LocalDateTime lastDebitDate, Integer creditScore, String creditAgency,
			String creditReportStatus, String creditReportReferenceId) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyBankDebitAndCreditInfo(String policyNumber, List<BankDebitAndCreditEntry> bankRecords) {
	}

	/* ================= 4. BENEFICIARIES ================= */

	@JsonInclude(Include.NON_NULL)
	public record BeneficiaryBrief(String beneficiaryId, String beneficiaryName, String relationship,
			BigDecimal allocationPercentage, String beneficiaryStatus) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyBeneficiariesInfo(String policyNumber, List<BeneficiaryBrief> beneficiaries) {
	}

	@JsonInclude(Include.NON_NULL)
	public record BeneficiaryAllocationEntry(String beneficiaryId, String beneficiaryName, String relationship,
			BigDecimal allocationPercentage, String beneficiaryStatus) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyBeneficiaryAllocationInfo(String policyNumber, int totalBeneficiaries,
			BigDecimal totalAllocationPercentage, List<BeneficiaryAllocationEntry> allocations) {
	}

	@JsonInclude(Include.NON_NULL)
	public record BeneficiaryIdentityEntry(String beneficiaryId, String beneficiaryName, String identityType,
			String identityNumber, String verificationReferenceId, String identityVerificationStatus,
			LocalDateTime identityVerifiedDate) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyBeneficiaryIdentityInfo(String policyNumber, List<BeneficiaryIdentityEntry> identities) {
	}

	@JsonInclude(Include.NON_NULL)
	public record BeneficiaryAuditEntry(String beneficiaryId, String beneficiaryName, String beneficiaryStatus,
			String deletedFlag, String createdBy, LocalDateTime createdDate, String updatedBy,
			LocalDateTime updatedDate, String message) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyBeneficiaryAuditInfo(String policyNumber, List<BeneficiaryAuditEntry> auditRecords) {
	}
}
