package com.insurance.agent.mcp.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.insurance.agent.ai.enums.PaymentModeEnum;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentAttemptDTO {

	private Long attemptId;
	private Long paymentDetailId;
	private String paymentTxnId;

	private Integer attemptNumber;
	private String transactionId;
	private String idempotencyKey;

	private BigDecimal attemptAmount;
	private String currencyCode;

	private PaymentModeEnum paymentMode;
	private String paymentGateway;

	private String gatewayPaymentId;
	private String gatewayOrderId;
	private String gatewayRequestId;
	private String gatewayTransactionId;
	private String gatewayReferenceId;

	private String attemptStatus;
	private String gatewayResponseCode;
	private String gatewayResponseMessage;
	private String failureCode;
	private String failureReason;

	private String referenceNo;
	private String providerReference;
	private String authorizationCode;
	private String retrievalReferenceNumber;
	private String networkTransactionId;

	private String paidByType;
	private String paidByReference;
	private String walletProvider;
	private String walletAccountReference;
	private String otherPaymentMethodDescription;

	private LocalDateTime initiatedDate;
	private LocalDateTime authorizedDate;
	private LocalDateTime responseReceivedDate;
	private LocalDateTime settledDate;
	private LocalDateTime failedDate;
	private LocalDateTime reversedDate;
	private String reversalReference;

	private String initiatedBy;
	private String initiatedByRole;
	private String sourceChannel;

	private List<UpiPaymentDetailsDTO> upiPaymentDetails = new ArrayList<>();
	private List<BankTransferPaymentDetailsDTO> bankTransferPaymentDetails = new ArrayList<>();
	private DebitCardPaymentDetailsDTO debitCardPaymentDetails;
	private CreditCardPaymentDetailsDTO creditCardPaymentDetails;
	private List<ChequePaymentDetailsDTO> chequePaymentDetails = new ArrayList<>();

	private Long version;
}
