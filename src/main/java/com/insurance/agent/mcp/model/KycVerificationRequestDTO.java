package com.insurance.agent.mcp.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.insurance.agent.ai.enums.KycDocumentType;
import com.insurance.agent.ai.enums.KycStatus;
import com.insurance.agent.ai.enums.VerificationActorType;
import com.insurance.agent.ai.enums.VerificationMode;
import com.insurance.agent.ai.enums.VerificationScope;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(Include.NON_NULL)
public class KycVerificationRequestDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotBlank
	private String action;

	private UUID VerificationId;

	private String customerNumber;

	/*
	 * Required when KYC is being performed for a policy.
	 */
	private String policyNumber;

	/*
	 * Required when verificationScope = BANK.
	 */
	private String bankAccountNumber;

	/*
	 * IDENTITY / BANK
	 */
	@NotNull
	private VerificationScope verificationScope;

	/*
	 * AUTOMATIC / MANUAL
	 */
	@NotNull
	private VerificationMode verificationMode; // Automatic Manual

	private KycStatus status;
	private String finalReasonCode;

	private String finalReason;

	private VerificationActorType decidedByType;

	private String decidedBy;
	/*
	 * ================= DOCUMENT =================
	 *
	 * Document is uploaded separately. This is the documentId returned by upload
	 * API.
	 */
	@NotNull
	private UUID documentId;

	@NotNull
	private KycDocumentType documentType;

	private String name;

	private UUID kycCaseId; // frontend ke pass agar already hai to bhejega
	private String userCode;
	private String email;

	private LocalDate dateOfBirth;

	private String gender;

	private String address;

	private String mobileNumber;

	private String aadhaarNumber;

	private String panNumber;

	private String drivingLicenseNumber;

	private String bankIfscCode;

	private String bankAccountHolderName;

	private String bankName;

	private String chequeNumber;

	private String statementNumber;
}