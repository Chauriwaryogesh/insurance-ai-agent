package com.insurance.agent.mcp.tools;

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
import com.insurance.agent.mcp.model.BankTransferPaymentDetailsDTO;
import com.insurance.agent.mcp.model.ChequePaymentDetailsDTO;
import com.insurance.agent.mcp.model.CreditCardPaymentDetailsDTO;
import com.insurance.agent.mcp.model.DebitCardPaymentDetailsDTO;
import com.insurance.agent.mcp.model.PaymentAttemptDTO;
import com.insurance.agent.mcp.model.PaymentDetailsDTO;
import com.insurance.agent.mcp.model.PaymentProjectionModels.BankTransferSafeItem;
import com.insurance.agent.mcp.model.PaymentProjectionModels.CardPaymentSafeItem;
import com.insurance.agent.mcp.model.PaymentProjectionModels.ChequePaymentSafeItem;
import com.insurance.agent.mcp.model.PaymentProjectionModels.UpiPaymentSafeItem;
import com.insurance.agent.mcp.model.PaymentsDTO;
import com.insurance.agent.mcp.model.PolicyDTO;
import com.insurance.agent.mcp.model.UpiPaymentDetailsDTO;
import com.insurance.agent.mcp.service.PaymentService;
import com.insurance.agent.mcp.service.PaymentService.PaymentSearchCriteria;
import com.insurance.agent.mcp.service.PaymentService.TransactionSearchCriteria;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Mode-specific safe Payment MCP tools (5 compact tools): - UPI, Bank Transfer,
 * Credit Card, Debit Card use GET /payments/transactions (lighter
 * List<PaymentsDTO>). - Cheque uses GET /payments/payment-details so
 * chequeNumber filtering runs server-side.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentModeTool implements AiAgentTools {

	private final PaymentService paymentService;
	private final McpTokenSizeLogger tokenLogger;

	@Override
	public ToolDomain getDomain() {
		return ToolDomain.PAYMENT_MODE;
	}

	@Tool(name = "getUpiPaymentDetails", description = "Get UPI payment details (VPA, UTR, app, mandate, status).")
	public List<UpiPaymentSafeItem> getUpiPaymentDetails(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Payment txn ID", required = false) String paymentTxnId,
			@ToolParam(description = "Reference or UTR", required = false) String referenceNo, ToolContext context) {

		long start = System.currentTimeMillis();
		List<PaymentsDTO> raw = fetchTransactions(TransactionSearchCriteria.builder()
				.policyNumber(sanitize(policyNumber)).customerNumber(sanitize(customerNumber))
				.paymentTxnId(sanitize(paymentTxnId)).referenceNo(sanitize(referenceNo)).paymentMode("UPI").build(),
				context);

		List<UpiPaymentSafeItem> result = new ArrayList<>();
		for (PaymentsDTO plan : raw) {
			for (PaymentDetailsDTO d : safeList(plan.getPaymentDetails())) {
				for (PaymentAttemptDTO a : safeList(d.getPaymentAttempts())) {
					for (UpiPaymentDetailsDTO u : safeList(a.getUpiPaymentDetails())) {
						result.add(new UpiPaymentSafeItem(firstNonBlank(d.getPolicyNumber(), plan.getPolicyNumber()),
								firstNonBlank(a.getPaymentTxnId(), d.getPaymentTxnId()),
								u.getPaymentAttemptId() != null ? u.getPaymentAttemptId() : a.getAttemptId(),
								u.getUpiId(), u.getPayerName(), u.getPayeeVpa(), u.getPayeeName(),
								u.getUpiTransactionId(), u.getUtrNumber(), u.getProviderName(), u.getPspName(),
								u.getAppName(), u.getCollectRequestId(), u.getMandateId(), u.getMandateReference(),
								u.getTransactionType(), u.getIntentReference(), u.getProviderResponseCode(),
								u.getProviderResponseMessage(), u.getProviderTransactionAt(),
								u.getRemittanceInformation()));
					}
				}
			}
		}
		return tokenLogger.logAndReturn("getUpiPaymentDetails", start, raw, result);
	}

	@Tool(name = "getBankTransferPaymentDetails", description = "Get NEFT/RTGS/IMPS transfer details (last-4 digits, UTR, IFSC).")
	public List<BankTransferSafeItem> getBankTransferPaymentDetails(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Payment txn ID", required = false) String paymentTxnId,
			@ToolParam(description = "Reference or UTR", required = false) String referenceNo, ToolContext context) {

		long start = System.currentTimeMillis();
		List<PaymentsDTO> raw = fetchTransactions(
				TransactionSearchCriteria.builder().policyNumber(sanitize(policyNumber))
						.customerNumber(sanitize(customerNumber)).paymentTxnId(sanitize(paymentTxnId))
						.referenceNo(sanitize(referenceNo)).paymentMode("BANK_TRANSFER").build(),
				context);

		List<BankTransferSafeItem> result = new ArrayList<>();
		for (PaymentsDTO plan : raw) {
			for (PaymentDetailsDTO d : safeList(plan.getPaymentDetails())) {
				for (PaymentAttemptDTO a : safeList(d.getPaymentAttempts())) {
					for (BankTransferPaymentDetailsDTO b : safeList(a.getBankTransferPaymentDetails())) {
						result.add(new BankTransferSafeItem(firstNonBlank(d.getPolicyNumber(), plan.getPolicyNumber()),
								firstNonBlank(a.getPaymentTxnId(), d.getPaymentTxnId()),
								b.getPaymentAttemptId() != null ? b.getPaymentAttemptId() : a.getAttemptId(),
								b.getAccountHolderName(), b.getBankName(), b.getIfscCode(),
								b.getAccountNumberLastFour(), b.getAccountType(), b.getBranchName(),
								b.getTransferType(), b.getBeneficiaryName(), b.getBeneficiaryAccountLastFour(),
								b.getBeneficiaryIfscCode(), b.getBeneficiaryBankName(), b.getUtrNumber(),
								b.getBankReferenceNumber(), b.getProviderReference(), b.getProviderResponseCode(),
								b.getProviderResponseMessage(), b.getRemittanceInformation(),
								b.getTransferInitiatedAt(), b.getTransferCompletedAt()));
					}
				}
			}
		}
		return tokenLogger.logAndReturn("getBankTransferPaymentDetails", start, raw, result);
	}

	@Tool(name = "getCreditCardPaymentDetails", description = "Get credit card payment details (cardLastFour only, brand, bank, 3DS).")
	public List<CardPaymentSafeItem> getCreditCardPaymentDetails(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Payment txn ID", required = false) String paymentTxnId,
			@ToolParam(description = "Transaction ID", required = false) String transactionId, ToolContext context) {

		long start = System.currentTimeMillis();
		List<PaymentsDTO> raw = fetchTransactions(
				TransactionSearchCriteria.builder().policyNumber(sanitize(policyNumber))
						.customerNumber(sanitize(customerNumber)).paymentTxnId(sanitize(paymentTxnId))
						.transactionId(sanitize(transactionId)).paymentMode("CREDIT_CARD").build(),
				context);

		List<CardPaymentSafeItem> result = new ArrayList<>();
		for (PaymentsDTO plan : raw) {
			for (PaymentDetailsDTO d : safeList(plan.getPaymentDetails())) {
				for (PaymentAttemptDTO a : safeList(d.getPaymentAttempts())) {
					CreditCardPaymentDetailsDTO cc = a.getCreditCardPaymentDetails();
					if (cc != null) {
						result.add(new CardPaymentSafeItem(firstNonBlank(d.getPolicyNumber(), plan.getPolicyNumber()),
								firstNonBlank(a.getPaymentTxnId(), d.getPaymentTxnId()),
								cc.getPaymentAttemptId() != null ? cc.getPaymentAttemptId() : a.getAttemptId(),
								"CREDIT_CARD", cc.getCardHolderName(), cc.getCardLastFour(), cc.getCardBrand(),
								cc.getCardNetwork(), cc.getIssuingBank(), cc.getIssuerCountryCode(),
								cc.getAuthorizationCode(), cc.getNetworkTransactionId(), cc.getProviderReference(),
								cc.getThreeDsTransactionId(), cc.getThreeDsStatus(),
								cc.getElectronicCommerceIndicator(), cc.getProviderResponseCode(),
								cc.getProviderResponseMessage(), cc.getCardPresentFlag()));
					}
				}
			}
		}
		return tokenLogger.logAndReturn("getCreditCardPaymentDetails", start, raw, result);
	}

	@Tool(name = "getDebitCardPaymentDetails", description = "Get debit card payment details (cardLastFour only, brand, bank, 3DS).")
	public List<CardPaymentSafeItem> getDebitCardPaymentDetails(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Payment txn ID", required = false) String paymentTxnId,
			@ToolParam(description = "Transaction ID", required = false) String transactionId, ToolContext context) {

		long start = System.currentTimeMillis();
		List<PaymentsDTO> raw = fetchTransactions(
				TransactionSearchCriteria.builder().policyNumber(sanitize(policyNumber))
						.customerNumber(sanitize(customerNumber)).paymentTxnId(sanitize(paymentTxnId))
						.transactionId(sanitize(transactionId)).paymentMode("DEBIT_CARD").build(),
				context);

		List<CardPaymentSafeItem> result = new ArrayList<>();
		for (PaymentsDTO plan : raw) {
			for (PaymentDetailsDTO d : safeList(plan.getPaymentDetails())) {
				for (PaymentAttemptDTO a : safeList(d.getPaymentAttempts())) {
					DebitCardPaymentDetailsDTO dc = a.getDebitCardPaymentDetails();
					if (dc != null) {
						result.add(new CardPaymentSafeItem(firstNonBlank(d.getPolicyNumber(), plan.getPolicyNumber()),
								firstNonBlank(a.getPaymentTxnId(), d.getPaymentTxnId()),
								dc.getPaymentAttemptId() != null ? dc.getPaymentAttemptId() : a.getAttemptId(),
								"DEBIT_CARD", dc.getCardHolderName(), dc.getCardLastFour(), dc.getCardBrand(),
								dc.getCardNetwork(), dc.getIssuingBank(), dc.getIssuerCountryCode(),
								dc.getAuthorizationCode(), dc.getNetworkTransactionId(), dc.getProviderReference(),
								dc.getThreeDsTransactionId(), dc.getThreeDsStatus(),
								dc.getElectronicCommerceIndicator(), dc.getProviderResponseCode(),
								dc.getProviderResponseMessage(), dc.getCardPresentFlag()));
					}
				}
			}
		}
		return tokenLogger.logAndReturn("getDebitCardPaymentDetails", start, raw, result);
	}

	@Tool(name = "getChequePaymentDetails", description = "Get cheque details, clearing/dishonour status, and drawer last-4.")
	public List<ChequePaymentSafeItem> getChequePaymentDetails(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Cheque number", required = false) String chequeNumber,
			@ToolParam(description = "Payment txn ID", required = false) String paymentTxnId, ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPaymentDetails(PaymentSearchCriteria.builder().policyNumber(sanitize(policyNumber))
				.customerNumber(sanitize(customerNumber)).chequeNumber(sanitize(chequeNumber))
				.paymentTxnId(sanitize(paymentTxnId)).paymentMode("CHEQUE").build(), context);

		List<ChequePaymentSafeItem> result = new ArrayList<>();
		for (PolicyDTO p : raw) {
			for (PaymentDetailsDTO d : extractFromPolicy(p)) {
				for (PaymentAttemptDTO a : safeList(d.getPaymentAttempts())) {
					for (ChequePaymentDetailsDTO ch : safeList(a.getChequePaymentDetails())) {
						result.add(new ChequePaymentSafeItem(firstNonBlank(d.getPolicyNumber(), p.getPolicyNumber()),
								firstNonBlank(a.getPaymentTxnId(), d.getPaymentTxnId()),
								ch.getPaymentAttemptId() != null ? ch.getPaymentAttemptId() : a.getAttemptId(),
								ch.getChequeNumber(), ch.getChequeDate(), ch.getChequeType(), ch.getBankName(),
								ch.getBankBranchName(), ch.getBankIfscCode(), ch.getMicrCode(), ch.getDrawerName(),
								ch.getDrawerAccountLastFour(), ch.getPayeeName(), ch.getDepositSlipNumber(),
								ch.getDepositBranchName(), ch.getDepositReferenceNumber(), ch.getDepositedAt(),
								ch.getBankReferenceNumber(), ch.getPositivePayConfirmationReference(),
								ch.getReturnedChequeReference(), ch.getInstrumentStatus(), ch.getClearingDate(),
								ch.getDishonourDate(), ch.getDishonourReason(), ch.getCollectedAt(),
								ch.getProcessedAt(), ch.getInstrumentDocumentReference(), ch.getRemarks()));
					}
				}
			}
		}
		return tokenLogger.logAndReturn("getChequePaymentDetails", start, raw, result);
	}

	private List<PaymentsDTO> fetchTransactions(TransactionSearchCriteria criteria, ToolContext context) {
		String token = context != null ? (String) context.getContext().get("token") : null;
		String userCode = context != null ? (String) context.getContext().get("userCode") : null;
		List<PaymentsDTO> result = paymentService.getTransactionDetails(criteria, token, userCode);
		return result == null ? Collections.emptyList() : result;
	}

	private List<PolicyDTO> fetchPaymentDetails(PaymentSearchCriteria criteria, ToolContext context) {
		String token = context != null ? (String) context.getContext().get("token") : null;
		String userCode = context != null ? (String) context.getContext().get("userCode") : null;
		List<PolicyDTO> result = paymentService.getPaymentsDetails(criteria, token, userCode);
		return result == null ? Collections.emptyList() : result;
	}

	private List<PaymentDetailsDTO> extractFromPolicy(PolicyDTO policy) {
		if (policy == null || policy.getPayments() == null)
			return Collections.emptyList();
		List<PaymentDetailsDTO> details = new ArrayList<>();
		for (PaymentsDTO plan : safeList(policy.getPayments())) {
			details.addAll(safeList(plan.getPaymentDetails()));
		}
		return details;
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