package com.insurance.agent.mcp.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.insurance.agent.ai.enums.KycDocumentType;
import com.insurance.agent.ai.enums.KycStatus;
import com.insurance.agent.ai.enums.VerificationActorType;
import com.insurance.agent.ai.enums.VerificationMode;
import com.insurance.agent.ai.enums.VerificationScope;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(Include.NON_NULL)
public class KycVerificationResponseDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/* ================= KYC CASE ================= */

	private UUID kycCaseId;

	private String customerNumber;

	/** Current overall KYC status. */
	private KycStatus kycStatus;

	private LocalDateTime verificationDate;

	private Long kycCaseVersion;

	private LocalDateTime kycCaseCreatedDate;

	private LocalDateTime kycCaseUpdatedDate;

	/* ================= VERIFICATION ================= */

	private UUID kycVerificationId;

	private String policyNumber;

	private String bankAccountNumber;

	/** IDENTITY or BANK */
	private VerificationScope verificationScope;

	/** AUTOMATIC or MANUAL */
	private VerificationMode verificationMode;

	/** 1 / 2 / 3 */
	private Integer attemptNumber;

	/** VERIFIED / UNVERIFIED */
	private KycStatus status;

	/* ================= DOCUMENT ================= */

	private UUID documentId;

	private KycDocumentType documentType;

	private String fileName;

	private String contentType;

	private Long fileSize;

	private String documentHash;

	private byte[] documentContent;

	/* ================= CUSTOMER SNAPSHOT ================= */

	private String name;

	private LocalDate dateOfBirth;

	private String gender;

	private String address;

	private String mobileNumber;

	/* ================= IDENTITY DETAILS ================= */

	private String aadhaarNumber;

	private String panNumber;

	private String drivingLicenseNumber;

	/* ================= BANK DETAILS ================= */

	private String bankIfscCode;

	private String bankAccountHolderName;

	private String bankName;

	/* ================= FINAL DECISION ================= */

	private String finalReasonCode;

	private String finalReason;

	/* ================= AI DETAILS ================= */

	private String verificationEngine;

	private String modelName;

	private String engineVersion;

	private BigDecimal aiConfidenceScore;

	private String aiRequestId;

	/* ================= DECISION ACTOR ================= */

	/** AI / ADMIN / SYSTEM */
	private VerificationActorType decidedByType;

	private String decidedBy;

	/* ================= TIMELINE ================= */

	private LocalDateTime requestedDate;

	private LocalDateTime completedDate;

	private LocalDateTime createdDate;

	private LocalDateTime updatedDate;
}