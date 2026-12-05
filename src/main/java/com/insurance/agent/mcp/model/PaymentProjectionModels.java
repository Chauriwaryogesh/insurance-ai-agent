package com.insurance.agent.mcp.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

/**
 * Lightweight Java 21 record projections for Payment MCP tools. Strictly
 * excludes sensitive payment credentials: - No cardNumber, cvv,
 * gatewayCardToken, expiryMonth, or expiryYear (cardLastFour only) - No raw
 * bank accountNumber, beneficiaryAccountNumber, or drawerAccountNumber
 * (lastFour only)
 */
public final class PaymentProjectionModels {

	private PaymentProjectionModels() {
	}

	/* ================= 1. PLAN & OBLIGATIONS ================= */

	@JsonInclude(Include.NON_NULL)
	public record PaymentSummaryItem(String policyNumber, String customerNumber, String paymentTxnId,
			Integer installmentNumber, String entryType, String paymentDirection, BigDecimal baseAmount,
			BigDecimal lateFeeAmount, String currencyCode, LocalDate dueDate, LocalDateTime paymentDate,
			String paymentStatus) {
	}

	@JsonInclude(Include.NON_NULL)
	public record InstallmentScheduleItem(String policyNumber, String paymentTxnId, Integer installmentNumber,
			String entryType, String entryReferenceId, String paymentDirection, BigDecimal baseAmount,
			BigDecimal lateFeeAmount, String currencyCode, LocalDate dueDate, LocalDate effectiveDate,
			LocalDateTime paymentDate, LocalDateTime settlementDate, String paymentStatus) {
	}

	@JsonInclude(Include.NON_NULL)
	public record OverdueInstallmentEntry(String paymentTxnId, Integer installmentNumber, BigDecimal baseAmount,
			BigDecimal lateFeeAmount, String currencyCode, LocalDate dueDate, Integer lateDays, String paymentStatus) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyOverdueSummary(String policyNumber, String customerNumber, int overdueCount,
			BigDecimal totalLateFeeAmount, List<OverdueInstallmentEntry> overdueItems) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PolicyPaymentCountsAndTotals(String policyNumber, String customerNumber, String currencyCode,
			long totalObligations, long paidCount, long pendingCount, long failedCount, long cancelledCount,
			BigDecimal totalBaseAmount, BigDecimal totalLateFeeAmount) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PaymentApprovalItem(String policyNumber, String paymentTxnId, Integer installmentNumber,
			String paymentStatus, String approvalRequiredFlag, String approvedBy, LocalDateTime approvedTime,
			String cancellationReason, String remarks) {
	}

	/* ================= 2. ATTEMPTS, FAILURES & GATEWAY ================= */

	@JsonInclude(Include.NON_NULL)
	public record PaymentAttemptBrief(String policyNumber, String paymentTxnId, Long attemptId, Integer attemptNumber,
			String transactionId, BigDecimal attemptAmount, String currencyCode, String paymentMode,
			String paymentGateway, String attemptStatus, LocalDateTime initiatedDate, LocalDateTime settledDate,
			String sourceChannel) {
	}

	@JsonInclude(Include.NON_NULL)
	public record FailedOrReversedAttemptItem(String policyNumber, String paymentTxnId, Long attemptId,
			Integer attemptNumber, String transactionId, BigDecimal attemptAmount, String currencyCode,
			String paymentMode, String paymentGateway, String attemptStatus, String gatewayResponseCode,
			String gatewayResponseMessage, String failureCode, String failureReason, LocalDateTime failedDate,
			LocalDateTime reversedDate, String reversalReference) {
	}

	@JsonInclude(Include.NON_NULL)
	public record GatewayReferenceItem(String policyNumber, String paymentTxnId, Long attemptId, String transactionId,
			String paymentGateway, String gatewayPaymentId, String gatewayOrderId, String gatewayRequestId,
			String gatewayTransactionId, String gatewayReferenceId, String referenceNo, String providerReference,
			String authorizationCode, String retrievalReferenceNumber, String networkTransactionId,
			LocalDateTime authorizedDate, LocalDateTime responseReceivedDate, LocalDateTime settledDate) {
	}

	@JsonInclude(Include.NON_NULL)
	public record WalletAndPayerItem(String policyNumber, String paymentTxnId, Long attemptId, String transactionId,
			String paymentMode, String attemptStatus, String paidByType, String paidByReference, String walletProvider,
			String walletAccountReference, String otherPaymentMethodDescription, String initiatedBy,
			String initiatedByRole, String sourceChannel) {
	}

	/* ================= 3. MODE-SPECIFIC SAFE DETAILS ================= */

	@JsonInclude(Include.NON_NULL)
	public record UpiPaymentSafeItem(String policyNumber, String paymentTxnId, Long paymentAttemptId, String upiId,
			String payerName, String payeeVpa, String payeeName, String upiTransactionId, String utrNumber,
			String providerName, String pspName, String appName, String collectRequestId, String mandateId,
			String mandateReference, String transactionType, String intentReference, String providerResponseCode,
			String providerResponseMessage, LocalDateTime providerTransactionAt, String remittanceInformation) {
	}

	@JsonInclude(Include.NON_NULL)
	public record BankTransferSafeItem(String policyNumber, String paymentTxnId, Long paymentAttemptId,
			String accountHolderName, String bankName, String ifscCode, String accountNumberLastFour,
			String accountType, String branchName, String transferType, String beneficiaryName,
			String beneficiaryAccountLastFour, String beneficiaryIfscCode, String beneficiaryBankName, String utrNumber,
			String bankReferenceNumber, String providerReference, String providerResponseCode,
			String providerResponseMessage, String remittanceInformation, LocalDateTime transferInitiatedAt,
			LocalDateTime transferCompletedAt) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CardPaymentSafeItem(String policyNumber, String paymentTxnId, Long paymentAttemptId, String cardType,
			String cardHolderName, String cardLastFour, String cardBrand, String cardNetwork, String issuingBank,
			String issuerCountryCode, String authorizationCode, String networkTransactionId, String providerReference,
			String threeDsTransactionId, String threeDsStatus, String electronicCommerceIndicator,
			String providerResponseCode, String providerResponseMessage, String cardPresentFlag) {
	}

	@JsonInclude(Include.NON_NULL)
	public record ChequePaymentSafeItem(String policyNumber, String paymentTxnId, Long paymentAttemptId,
			String chequeNumber, LocalDate chequeDate, String chequeType, String bankName, String bankBranchName,
			String bankIfscCode, String micrCode, String drawerName, String drawerAccountLastFour, String payeeName,
			String depositSlipNumber, String depositBranchName, String depositReferenceNumber,
			LocalDateTime depositedAt, String bankReferenceNumber, String positivePayConfirmationReference,
			String returnedChequeReference, String instrumentStatus, LocalDate clearingDate, LocalDate dishonourDate,
			String dishonourReason, LocalDateTime collectedAt, LocalDateTime processedAt,
			String instrumentDocumentReference, String remarks) {
	}

	/* ================= 4. AUDIT ================= */

	@JsonInclude(Include.NON_NULL)
	public record PaymentAuditItem(String policyNumber, Long paymentId, String paymentTxnId, Integer installmentNumber,
			String sourceSystem, String createdBy, LocalDateTime createdDate, String updatedBy,
			LocalDateTime updatedDate, String remarks) {
	}
}
