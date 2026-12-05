package com.insurance.agent.mcp.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.insurance.agent.ai.enums.PaymentEntryType;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentDetailsDTO {

	// Primary key and parent reference
	private Long paymentDetailId;
	private Long paymentId;

	// Stable installment / payout identifier
	private String paymentTxnId;

	// Business obligation
	private PaymentEntryType entryType;
	private Integer installmentNumber;
	private String entryReferenceId;
	private String paymentDirection;

	// Amount details
	private BigDecimal baseAmount;
	private BigDecimal lateFeeAmount;
	private String currencyCode;

	// Schedule and settlement
	private LocalDate dueDate;
	private LocalDate effectiveDate;
	private LocalDateTime paymentDate;
	private LocalDateTime settlementDate;
	private Integer lateDays;

	// Current obligation status
	private String paymentStatus;

	// Approval and cancellation
	private String approvalRequiredFlag;
	private String approvedBy;
	private LocalDateTime approvedTime;
	private String cancellationReason;
	private String remarks;

	// Record audit
	private String sourceSystem;
	private String createdBy;
	private LocalDateTime createdDate;
	private String updatedBy;
	private LocalDateTime updatedDate;

	private String policyNumber;
	private String customerNumber;
	private Long version;

	// One installment / payout -> multiple attempts
	private List<PaymentAttemptDTO> paymentAttempts = new ArrayList<>();
}