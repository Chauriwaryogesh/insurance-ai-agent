package com.insurance.agent.mcp.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentTimelineDTO {

	// Timeline event details
	private String eventType;
	private String title;
	private String policyNumber;

	// Parent payment plan
	private Long paymentId;
	private String customerNumber;

	// Installment / payout details
	private Long paymentDetailId;
	private String paymentTxnId;
	private String entryType;
	private Integer installmentNumber;
	private String entryReferenceId;
	private String paymentDirection;

	// Amount details
	private BigDecimal baseAmount;
	private BigDecimal lateFeeAmount;
	private String currencyCode;

	// Schedule and payment dates
	private LocalDate dueDate;
	private LocalDate effectiveDate;
	private LocalDateTime paymentDate;
	private LocalDateTime settlementDate;
	private Integer lateDays;

	// Timeline event
	private LocalDateTime eventDate;
	private String status;
	private String message;

	// Child payment attempts
	private List<PaymentTimelineAttemptDTO> attempts = new ArrayList<>();
}
