package com.insurance.agent.mcp.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.insurance.agent.ai.enums.PaymentModeEnum;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@SuppressWarnings("unused")
@RequiredArgsConstructor
@ToString
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class PaymentTimelineAttemptDTO {

	private Long attemptId;
	private Integer attemptNumber;
	private String transactionId;

	private BigDecimal attemptAmount;
	private String currencyCode;

	private PaymentModeEnum paymentMode;
	private String paymentGateway;

	// Gateway identifiers
	private String gatewayPaymentId;
	private String gatewayOrderId;
	private String gatewayRequestId;
	private String gatewayTransactionId;
	private String gatewayReferenceId;

	// Attempt result
	private String referenceNo;
	private String attemptStatus;
	private String gatewayResponseCode;
	private String gatewayResponseMessage;
	private String failureCode;
	private String failureReason;

	// Additional payment references
	private String providerReference;
	private String authorizationCode;
	private String retrievalReferenceNumber;
	private String networkTransactionId;

	// Attempt lifecycle
	private LocalDateTime initiatedDate;
	private LocalDateTime authorizedDate;
	private LocalDateTime responseReceivedDate;
	private LocalDateTime settledDate;
	private LocalDateTime failedDate;
	private LocalDateTime reversedDate;
}
