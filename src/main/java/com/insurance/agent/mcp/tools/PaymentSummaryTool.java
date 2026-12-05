package com.insurance.agent.mcp.tools;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import com.insurance.agent.mcp.model.PaymentDetailsDTO;
import com.insurance.agent.mcp.model.PaymentProjectionModels.InstallmentScheduleItem;
import com.insurance.agent.mcp.model.PaymentProjectionModels.OverdueInstallmentEntry;
import com.insurance.agent.mcp.model.PaymentProjectionModels.PaymentApprovalItem;
import com.insurance.agent.mcp.model.PaymentProjectionModels.PaymentAuditItem;
import com.insurance.agent.mcp.model.PaymentProjectionModels.PaymentSummaryItem;
import com.insurance.agent.mcp.model.PaymentProjectionModels.PolicyOverdueSummary;
import com.insurance.agent.mcp.model.PaymentProjectionModels.PolicyPaymentCountsAndTotals;
import com.insurance.agent.mcp.model.PaymentsDTO;
import com.insurance.agent.mcp.model.PolicyDTO;
import com.insurance.agent.mcp.service.PaymentService;
import com.insurance.agent.mcp.service.PaymentService.PaymentSearchCriteria;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentSummaryTool implements AiAgentTools {

	private final PaymentService paymentService;
	private final McpTokenSizeLogger tokenLogger;

	@Override
	public ToolDomain getDomain() {
		return ToolDomain.PAYMENT_SUMMARY;
	}

	@Tool(name = "searchPaymentsSummary", description = "Search payments by policy, customer, txnId, status, or dueDate.")
	public List<PaymentSummaryItem> searchPaymentsSummary(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Payment txn ID", required = false) String paymentTxnId,
			@ToolParam(description = "Payment status", required = false) String paymentStatus,
			@ToolParam(description = "Payment direction", required = false) String paymentDirection,
			@ToolParam(description = "Due date YYYY-MM-DD", required = false) String dueDate,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPayments(PaymentSearchCriteria.builder().policyNumber(sanitize(policyNumber))
				.customerNumber(sanitize(customerNumber)).paymentTxnId(sanitize(paymentTxnId))
				.paymentStatus(sanitize(paymentStatus)).paymentDirection(sanitize(paymentDirection))
				.dueDate(parseDate(dueDate)).build(), context);

		List<PaymentSummaryItem> result = new ArrayList<>();
		for (PolicyDTO p : raw) {
			for (PaymentDetailsDTO d : extractPaymentDetails(p)) {
				result.add(new PaymentSummaryItem(firstNonBlank(d.getPolicyNumber(), p.getPolicyNumber()),
						firstNonBlank(d.getCustomerNumber(), p.getCustomerNumber()), d.getPaymentTxnId(),
						d.getInstallmentNumber(), enumName(d.getEntryType()), d.getPaymentDirection(),
						d.getBaseAmount(), d.getLateFeeAmount(), d.getCurrencyCode(), d.getDueDate(),
						d.getPaymentDate(), d.getPaymentStatus()));
			}
		}
		return tokenLogger.logAndReturn("searchPaymentsSummary", start, raw, result);
	}

	@Tool(name = "getInstallmentScheduleAndStatus", description = "Get installment schedule, due/payment/settlement dates, and status.")
	public List<InstallmentScheduleItem> getInstallmentScheduleAndStatus(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Payment txn ID", required = false) String paymentTxnId,
			@ToolParam(description = "Settlement date YYYY-MM-DD", required = false) String settlementDate,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPayments(PaymentSearchCriteria.builder().policyNumber(sanitize(policyNumber))
				.customerNumber(sanitize(customerNumber)).paymentTxnId(sanitize(paymentTxnId))
				.settlementDate(parseDate(settlementDate)).build(), context);

		List<InstallmentScheduleItem> result = new ArrayList<>();
		for (PolicyDTO p : raw) {
			for (PaymentDetailsDTO d : extractPaymentDetails(p)) {
				result.add(new InstallmentScheduleItem(firstNonBlank(d.getPolicyNumber(), p.getPolicyNumber()),
						d.getPaymentTxnId(), d.getInstallmentNumber(), enumName(d.getEntryType()),
						d.getEntryReferenceId(), d.getPaymentDirection(), d.getBaseAmount(), d.getLateFeeAmount(),
						d.getCurrencyCode(), d.getDueDate(), d.getEffectiveDate(), d.getPaymentDate(),
						d.getSettlementDate(), d.getPaymentStatus()));
			}
		}
		return tokenLogger.logAndReturn("getInstallmentScheduleAndStatus", start, raw, result);
	}

	@Tool(name = "getOverdueAndLateFeeDetails", description = "Get overdue installments, late days, and total late fees.")
	public List<PolicyOverdueSummary> getOverdueAndLateFeeDetails(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPayments(PaymentSearchCriteria.builder().policyNumber(sanitize(policyNumber))
				.customerNumber(sanitize(customerNumber)).build(), context);

		List<PolicyOverdueSummary> result = new ArrayList<>();
		for (PolicyDTO p : raw) {
			List<OverdueInstallmentEntry> entries = extractPaymentDetails(p).stream()
					.filter(this::isOverdueOrHasLateFee)
					.map(d -> new OverdueInstallmentEntry(d.getPaymentTxnId(), d.getInstallmentNumber(),
							d.getBaseAmount(), d.getLateFeeAmount(), d.getCurrencyCode(), d.getDueDate(),
							d.getLateDays(), d.getPaymentStatus()))
					.toList();
			BigDecimal totalLate = entries.stream().map(OverdueInstallmentEntry::lateFeeAmount)
					.filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
			result.add(new PolicyOverdueSummary(p.getPolicyNumber(), p.getCustomerNumber(), entries.size(), totalLate, entries));
		}
		return tokenLogger.logAndReturn("getOverdueAndLateFeeDetails", start, raw, result);
	}

	@Tool(name = "getPaymentCountsAndTotals", description = "Get paid, pending, failed, cancelled payment counts and totals.")
	public List<PolicyPaymentCountsAndTotals> getPaymentCountsAndTotals(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPayments(PaymentSearchCriteria.builder().policyNumber(sanitize(policyNumber))
				.customerNumber(sanitize(customerNumber)).build(), context);

		List<PolicyPaymentCountsAndTotals> result = new ArrayList<>();
		for (PolicyDTO p : raw) {
			List<PaymentDetailsDTO> details = extractPaymentDetails(p);
			long paid = details.stream().filter(d -> statusContains(d.getPaymentStatus(), "PAID", "SUCCESS", "SETTLED", "COMPLETED")).count();
			long pending = details.stream().filter(d -> statusContains(d.getPaymentStatus(), "PENDING", "DUE", "INITIATED", "UNPAID", "IN_PROGRESS")).count();
			long failed = details.stream().filter(d -> statusContains(d.getPaymentStatus(), "FAIL", "REJECT", "DECLIN", "BOUNCE")).count();
			long cancelled = details.stream().filter(d -> statusContains(d.getPaymentStatus(), "CANCEL", "REVERS")).count();
			BigDecimal totalBase = details.stream().map(PaymentDetailsDTO::getBaseAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
			BigDecimal totalLate = details.stream().map(PaymentDetailsDTO::getLateFeeAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
			String currency = details.stream().map(PaymentDetailsDTO::getCurrencyCode).filter(this::hasText).findFirst().orElse(p.getCurrencyCode());
			result.add(new PolicyPaymentCountsAndTotals(p.getPolicyNumber(), p.getCustomerNumber(), currency,
					details.size(), paid, pending, failed, cancelled, totalBase, totalLate));
		}
		return tokenLogger.logAndReturn("getPaymentCountsAndTotals", start, raw, result);
	}

	@Tool(name = "getPaymentApprovalAndCancellation", description = "Get payment approver, approval time, and cancellation reason.")
	public List<PaymentApprovalItem> getPaymentApprovalAndCancellation(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Payment txn ID", required = false) String paymentTxnId,
			@ToolParam(description = "Approver code", required = false) String approvedBy,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPayments(PaymentSearchCriteria.builder().policyNumber(sanitize(policyNumber))
				.customerNumber(sanitize(customerNumber)).paymentTxnId(sanitize(paymentTxnId))
				.approvedBy(sanitize(approvedBy)).build(), context);

		List<PaymentApprovalItem> result = new ArrayList<>();
		for (PolicyDTO p : raw) {
			for (PaymentDetailsDTO d : extractPaymentDetails(p)) {
				result.add(new PaymentApprovalItem(firstNonBlank(d.getPolicyNumber(), p.getPolicyNumber()),
						d.getPaymentTxnId(), d.getInstallmentNumber(), d.getPaymentStatus(),
						d.getApprovalRequiredFlag(), d.getApprovedBy(), d.getApprovedTime(), d.getCancellationReason(),
						d.getRemarks()));
			}
		}
		return tokenLogger.logAndReturn("getPaymentApprovalAndCancellation", start, raw, result);
	}

	@Tool(name = "getPaymentAuditTrail", description = "Get payment record created/updated audit metadata and remarks.")
	public List<PaymentAuditItem> getPaymentAuditTrail(
			@ToolParam(description = "Policy number", required = false) String policyNumber,
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "Payment txn ID", required = false) String paymentTxnId,
			ToolContext context) {

		long start = System.currentTimeMillis();
		List<PolicyDTO> raw = fetchPayments(PaymentSearchCriteria.builder().policyNumber(sanitize(policyNumber))
				.customerNumber(sanitize(customerNumber)).paymentTxnId(sanitize(paymentTxnId)).build(), context);

		List<PaymentAuditItem> result = new ArrayList<>();
		for (PolicyDTO p : raw) {
			for (PaymentDetailsDTO d : extractPaymentDetails(p)) {
				result.add(new PaymentAuditItem(firstNonBlank(d.getPolicyNumber(), p.getPolicyNumber()),
						d.getPaymentId(), d.getPaymentTxnId(), d.getInstallmentNumber(), d.getSourceSystem(),
						d.getCreatedBy(), d.getCreatedDate(), d.getUpdatedBy(), d.getUpdatedDate(), d.getRemarks()));
			}
		}
		return tokenLogger.logAndReturn("getPaymentAuditTrail", start, raw, result);
	}

	private List<PolicyDTO> fetchPayments(PaymentSearchCriteria criteria, ToolContext context) {
		String token = context != null ? (String) context.getContext().get("token") : null;
		String userCode = context != null ? (String) context.getContext().get("userCode") : null;
		List<PolicyDTO> result = paymentService.getPaymentsDetails(criteria, token, userCode);
		return result == null ? Collections.emptyList() : result;
	}

	private List<PaymentDetailsDTO> extractPaymentDetails(PolicyDTO policy) {
		if (policy == null || policy.getPayments() == null) return Collections.emptyList();
		List<PaymentDetailsDTO> details = new ArrayList<>();
		for (PaymentsDTO plan : safeList(policy.getPayments())) {
			details.addAll(safeList(plan.getPaymentDetails()));
		}
		return details;
	}

	private boolean isOverdueOrHasLateFee(PaymentDetailsDTO d) {
		return (d.getLateDays() != null && d.getLateDays() > 0)
				|| (d.getLateFeeAmount() != null && d.getLateFeeAmount().compareTo(BigDecimal.ZERO) > 0)
				|| statusContains(d.getPaymentStatus(), "OVERDUE", "LATE");
	}

	private boolean statusContains(String status, String... keywords) {
		if (!hasText(status)) return false;
		String upper = status.toUpperCase();
		for (String kw : keywords) {
			if (upper.contains(kw)) return true;
		}
		return false;
	}

	private LocalDate parseDate(String v) {
		String clean = sanitize(v);
		if (clean == null) return null;
		try {
			return LocalDate.parse(clean);
		} catch (Exception e) {
			return null;
		}
	}

	private String enumName(Enum<?> v) { return v != null ? v.name() : null; }
	private String firstNonBlank(String a, String b) { return hasText(a) ? a : b; }
	private String sanitize(String v) {
		if (v == null) return null;
		String t = v.trim();
		return (t.isEmpty() || "null".equalsIgnoreCase(t)) ? null : t;
	}
	private boolean hasText(String v) { return v != null && !v.trim().isEmpty(); }
	private <T> List<T> safeList(List<T> list) {
		return list == null ? Collections.emptyList() : list.stream().filter(Objects::nonNull).toList();
	}
}