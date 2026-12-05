package com.insurance.agent.mcp.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Data;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Data
@RequiredArgsConstructor
public class ChequePaymentDetailsDTO {

	private Long id;

	private Long paymentAttemptId;

	// Cheque instrument details
	private String chequeNumber;
	private LocalDate chequeDate;
	private String chequeType;

	// Bank details
	private String bankName;
	private String bankBranchName;
	private String bankIfscCode;
	private String micrCode;

	// Account holder / drawer details
	private String drawerName;
	private String drawerAccountNumber;
	private String drawerAccountLastFour;

	// Payee details
	private String payeeName;

	// Deposit details
	private String depositSlipNumber;
	private String depositBranchName;
	private String depositReferenceNumber;
	private LocalDateTime depositedAt;

	// Bank / clearing references
	private String bankReferenceNumber;
	private String positivePayConfirmationReference;
	private String returnedChequeReference;

	// Cheque lifecycle
	private String instrumentStatus;
	private LocalDate clearingDate;
	private LocalDate dishonourDate;
	private String dishonourReason;
	private LocalDateTime collectedAt;
	private LocalDateTime processedAt;

	// Document storage reference, not the actual image/file
	private String instrumentDocumentReference;

	private String remarks;
}
