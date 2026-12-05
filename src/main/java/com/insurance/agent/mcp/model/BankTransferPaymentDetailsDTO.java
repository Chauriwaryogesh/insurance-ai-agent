package com.insurance.agent.mcp.model;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BankTransferPaymentDetailsDTO {

	private Long id;
	private Long paymentAttemptId;
	private Long paymentDetailsId;
	private String accountHolderName;
	private String bankName;
	private String ifscCode;

	// Request-only raw input. Encrypt in the service before writing to the entity.
	@JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
	private String accountNumber;
	private String accountNumberLastFour;

	private String accountType;
	private String branchName;
	private String bankCode;
	private String transferType;
	private String beneficiaryName;

	@JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
	private String beneficiaryAccountNumber;
	private String beneficiaryAccountLastFour;
	private String beneficiaryIfscCode;
	private String beneficiaryBankName;

	private String utrNumber;
	private String bankReferenceNumber;
	private String providerReference;
	private String providerResponseCode;
	private String providerResponseMessage;
	private String remittanceInformation;
	private LocalDateTime transferInitiatedAt;
	private LocalDateTime transferCompletedAt;
}
