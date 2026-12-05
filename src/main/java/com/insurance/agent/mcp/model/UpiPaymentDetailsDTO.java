package com.insurance.agent.mcp.model;

import java.time.LocalDateTime;

import lombok.Data;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Data
@RequiredArgsConstructor
public class UpiPaymentDetailsDTO {

	private Long id;
	private Long paymentAttemptId;
	private Long paymentDetailsId;
	private String upiId;
	private String payerName;
	private String payeeVpa;
	private String payeeName;
	private String upiTransactionId;
	private String utrNumber;
	private String providerReference;
	private String providerName;
	private String pspName;
	private String appName;
	private String collectRequestId;
	private String mandateId;
	private String mandateReference;
	private String transactionType;
	private String intentReference;
	private String providerResponseCode;
	private String providerResponseMessage;
	private LocalDateTime providerTransactionAt;
	private String remittanceInformation;
}
