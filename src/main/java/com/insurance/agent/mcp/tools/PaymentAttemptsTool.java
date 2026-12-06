package com.insurance.agent.mcp.tools;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
import com.insurance.agent.mcp.model.PaymentAttemptDTO;
import com.insurance.agent.mcp.model.PaymentDetailsDTO;
import com.insurance.agent.mcp.model.PaymentProjectionModels.FailedOrReversedAttemptItem;
import com.insurance.agent.mcp.model.PaymentProjectionModels.GatewayReferenceItem;
import com.insurance.agent.mcp.model.PaymentProjectionModels.PaymentAttemptBrief;
import com.insurance.agent.mcp.model.PaymentProjectionModels.WalletAndPayerItem;
import com.insurance.agent.mcp.model.PaymentsDTO;
import com.insurance.agent.mcp.service.PaymentService;
import com.insurance.agent.mcp.service.PaymentService.TransactionSearchCriteria;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Payment Attempts & Transaction History MCP tools (5 compact tools) backed by
 * GET /payments/transactions (returns List<PaymentsDTO> directly with
 * date-range support).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentAttemptsTool implements AiAgentTools {

	private final PaymentService paymentService;
	private final McpTokenSizeLogger tokenLogger;

	@Override
	public ToolDomain getDomain() {
		return ToolDomain.PAYMENT_ATTEMPTS;
	}

	@Tool(name = "getPaymentAttemptsSummary", description = "Get payment attempts, mode, gateway, and attempt status.")
	public List<PaymentAttemptBrief> getPaymentAttemptsSummary(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Payment txn ID", required = false) String paymentTxnId,
			@ToolParam(description = "Transaction ID", required = false) String transactionId,
			@ToolParam(description = "Payment mode", required = false) String paymentMode, ToolContext context) {

		long start = System.currentTimeMillis();
		List<PaymentsDTO> raw = fetchTransactions(
				TransactionSearchCriteria.builder().policyNumber(sanitize(policyNumber))
						.customerNumber(sanitize(customerNumber)).paymentTxnId(sanitize(paymentTxnId))
						.transactionId(sanitize(transactionId)).paymentMode(sanitize(paymentMode)).build(),
				context);

		return tokenLogger.logAndReturn("getPaymentAttemptsSummary", start, raw, toAttemptBriefs(raw));
	}

	@Tool(name = "searchTransactionsByDateRange", description = "Search transaction history by payment or settlement date range (YYYY-MM-DD).")
	public List<PaymentAttemptBrief> searchTransactionsByDateRange(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Payment status", required = false) String paymentStatus,
			@ToolParam(description = "Payment from date YYYY-MM-DD", required = false) String paymentFrom,
			@ToolParam(description = "Payment to date YYYY-MM-DD", required = false) String paymentTo,
			@ToolParam(description = "Settlement from date YYYY-MM-DD", required = false) String settlementFrom,
			@ToolParam(description = "Settlement to date YYYY-MM-DD", required = false) String settlementTo,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PaymentsDTO> raw = fetchTransactions(
				TransactionSearchCriteria.builder().policyNumber(sanitize(policyNumber))
						.customerNumber(sanitize(customerNumber)).paymentStatus(sanitize(paymentStatus))
						.paymentFrom(parseStartOfDay(paymentFrom)).paymentTo(parseEndOfDay(paymentTo))
						.settlementFrom(parseDate(settlementFrom)).settlementTo(parseDate(settlementTo)).build(),
				context);

		return tokenLogger.logAndReturn("searchTransactionsByDateRange", start, raw, toAttemptBriefs(raw));
	}

	@Tool(name = "getFailedOrReversedPayments", description = "Get failed or reversed payment attempts with failure reasons.")
	public List<FailedOrReversedAttemptItem> getFailedOrReversedPayments(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Payment txn ID", required = false) String paymentTxnId,
			@ToolParam(description = "Transaction ID", required = false) String transactionId, ToolContext context) {

		long start = System.currentTimeMillis();
		List<PaymentsDTO> raw = fetchTransactions(TransactionSearchCriteria.builder()
				.policyNumber(sanitize(policyNumber)).customerNumber(sanitize(customerNumber))
				.paymentTxnId(sanitize(paymentTxnId)).transactionId(sanitize(transactionId)).build(), context);

		List<FailedOrReversedAttemptItem> result = new ArrayList<>();
		for (PaymentsDTO plan : raw) {
			for (PaymentDetailsDTO d : safeList(plan.getPaymentDetails())) {
				for (PaymentAttemptDTO a : safeList(d.getPaymentAttempts())) {
					if (isFailedOrReversed(a)) {
						result.add(new FailedOrReversedAttemptItem(
								firstNonBlank(d.getPolicyNumber(), plan.getPolicyNumber()),
								firstNonBlank(a.getPaymentTxnId(), d.getPaymentTxnId()), a.getAttemptId(),
								a.getAttemptNumber(), a.getTransactionId(), a.getAttemptAmount(), a.getCurrencyCode(),
								enumName(a.getPaymentMode()), a.getPaymentGateway(), a.getAttemptStatus(),
								a.getGatewayResponseCode(), a.getGatewayResponseMessage(), a.getFailureCode(),
								a.getFailureReason(), a.getFailedDate(), a.getReversedDate(),
								a.getReversalReference()));
					}
				}
			}
		}
		return tokenLogger.logAndReturn("getFailedOrReversedPayments", start, raw, result);
	}

	@Tool(name = "getGatewayAndReferenceIds", description = "Get gateway IDs, order IDs, auth codes, and reference numbers.")
	public List<GatewayReferenceItem> getGatewayAndReferenceIds(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Payment txn ID", required = false) String paymentTxnId,
			@ToolParam(description = "Transaction ID", required = false) String transactionId,
			@ToolParam(description = "Parent transaction ID", required = false) String parentTransactionId,
			@ToolParam(description = "Gateway payment ID", required = false) String gatewayPaymentId,
			@ToolParam(description = "Reference number", required = false) String referenceNo, ToolContext context) {

		long start = System.currentTimeMillis();
		List<PaymentsDTO> raw = fetchTransactions(TransactionSearchCriteria.builder()
				.policyNumber(sanitize(policyNumber)).paymentTxnId(sanitize(paymentTxnId))
				.transactionId(sanitize(transactionId)).parentTransactionId(sanitize(parentTransactionId))
				.gatewayPaymentId(sanitize(gatewayPaymentId)).referenceNo(sanitize(referenceNo)).build(), context);

		List<GatewayReferenceItem> result = new ArrayList<>();
		for (PaymentsDTO plan : raw) {
			for (PaymentDetailsDTO d : safeList(plan.getPaymentDetails())) {
				for (PaymentAttemptDTO a : safeList(d.getPaymentAttempts())) {
					result.add(new GatewayReferenceItem(firstNonBlank(d.getPolicyNumber(), plan.getPolicyNumber()),
							firstNonBlank(a.getPaymentTxnId(), d.getPaymentTxnId()), a.getAttemptId(),
							a.getTransactionId(), a.getPaymentGateway(), a.getGatewayPaymentId(), a.getGatewayOrderId(),
							a.getGatewayRequestId(), a.getGatewayTransactionId(), a.getGatewayReferenceId(),
							a.getReferenceNo(), a.getProviderReference(), a.getAuthorizationCode(),
							a.getRetrievalReferenceNumber(), a.getNetworkTransactionId(), a.getAuthorizedDate(),
							a.getResponseReceivedDate(), a.getSettledDate()));
				}
			}
		}
		return tokenLogger.logAndReturn("getGatewayAndReferenceIds", start, raw, result);
	}

	@Tool(name = "getWalletAndOtherPaymentDetails", description = "Get payer, initiator, wallet provider, and other payment method info.")
	public List<WalletAndPayerItem> getWalletAndOtherPaymentDetails(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Paid by type", required = false) String paidByType,
			@ToolParam(description = "Paid by reference", required = false) String paidByReference,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PaymentsDTO> raw = fetchTransactions(TransactionSearchCriteria.builder()
				.policyNumber(sanitize(policyNumber)).customerNumber(sanitize(customerNumber))
				.paidByType(sanitize(paidByType)).paidByReference(sanitize(paidByReference)).build(), context);

		List<WalletAndPayerItem> result = new ArrayList<>();
		for (PaymentsDTO plan : raw) {
			for (PaymentDetailsDTO d : safeList(plan.getPaymentDetails())) {
				for (PaymentAttemptDTO a : safeList(d.getPaymentAttempts())) {
					result.add(new WalletAndPayerItem(firstNonBlank(d.getPolicyNumber(), plan.getPolicyNumber()),
							firstNonBlank(a.getPaymentTxnId(), d.getPaymentTxnId()), a.getAttemptId(),
							a.getTransactionId(), enumName(a.getPaymentMode()), a.getAttemptStatus(), a.getPaidByType(),
							a.getPaidByReference(), a.getWalletProvider(), a.getWalletAccountReference(),
							a.getOtherPaymentMethodDescription(), a.getInitiatedBy(), a.getInitiatedByRole(),
							a.getSourceChannel()));
				}
			}
		}
		return tokenLogger.logAndReturn("getWalletAndOtherPaymentDetails", start, raw, result);
	}

	private List<PaymentAttemptBrief> toAttemptBriefs(List<PaymentsDTO> raw) {
		List<PaymentAttemptBrief> result = new ArrayList<>();
		for (PaymentsDTO plan : raw) {
			for (PaymentDetailsDTO d : safeList(plan.getPaymentDetails())) {
				for (PaymentAttemptDTO a : safeList(d.getPaymentAttempts())) {
					result.add(new PaymentAttemptBrief(firstNonBlank(d.getPolicyNumber(), plan.getPolicyNumber()),
							firstNonBlank(a.getPaymentTxnId(), d.getPaymentTxnId()), a.getAttemptId(),
							a.getAttemptNumber(), a.getTransactionId(), a.getAttemptAmount(), a.getCurrencyCode(),
							enumName(a.getPaymentMode()), a.getPaymentGateway(), a.getAttemptStatus(),
							a.getInitiatedDate(), a.getSettledDate(), a.getSourceChannel()));
				}
			}
		}
		return result;
	}

	private List<PaymentsDTO> fetchTransactions(TransactionSearchCriteria criteria, ToolContext context) {
		String token = context != null ? (String) context.getContext().get("token") : null;
		String userCode = context != null ? (String) context.getContext().get("userCode") : null;
		List<PaymentsDTO> result = paymentService.getTransactionDetails(criteria, token, userCode);
		return result == null ? Collections.emptyList() : result;
	}

	private boolean isFailedOrReversed(PaymentAttemptDTO a) {
		return hasText(a.getFailureCode()) || hasText(a.getFailureReason()) || a.getFailedDate() != null
				|| a.getReversedDate() != null
				|| statusContains(a.getAttemptStatus(), "FAIL", "REVERS", "DECLIN", "REJECT", "BOUNCE", "ERROR");
	}

	private boolean statusContains(String status, String... keywords) {
		if (!hasText(status))
			return false;
		String upper = status.toUpperCase();
		for (String kw : keywords) {
			if (upper.contains(kw))
				return true;
		}
		return false;
	}

	private LocalDate parseDate(String v) {
		String clean = sanitize(v);
		if (clean == null)
			return null;
		try {
			return LocalDate.parse(clean);
		} catch (Exception e) {
			return null;
		}
	}

	private LocalDateTime parseStartOfDay(String v) {
		LocalDate d = parseDate(v);
		return d != null ? d.atStartOfDay() : null;
	}

	private LocalDateTime parseEndOfDay(String v) {
		LocalDate d = parseDate(v);
		return d != null ? d.atTime(23, 59, 59) : null;
	}

	private String enumName(Enum<?> v) {
		return v != null ? v.name() : null;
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