package com.insurance.agent.mcp.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.insurance.agent.ai.enums.KycCheckType;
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
public class KycTrackerHistoryDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/*
	 * ========================================================= KYC CASE
	 * =========================================================
	 */

	private UUID kycCaseId;

	private String customerNumber;

	private KycStatus currentKycStatus;

	private LocalDateTime verificationDate;

	private Long kycCaseVersion;

	private LocalDateTime kycCaseCreatedDate;

	private LocalDateTime kycCaseUpdatedDate;

	/*
	 * ========================================================= ATTEMPT TRACKER
	 * =========================================================
	 */

	private UUID attemptTrackerId;

	/** IDENTITY / BANK */
	private VerificationScope verificationScope;

	/** AUTOMATIC / MANUAL */
	private VerificationMode verificationMode;

	/** Attempts already consumed. */
	private Integer attemptCount;

	private LocalDateTime lastAttemptDate;

	/** Next date on which another attempt is allowed. */
	private LocalDateTime nextEligibleDate;

	private Long attemptTrackerVersion;

	private LocalDateTime attemptTrackerCreatedDate;

	private LocalDateTime attemptTrackerUpdatedDate;

	/*
	 * ========================================================= VERIFICATION
	 * HISTORY =========================================================
	 */

	private UUID kycVerificationId;

	private String policyNumber;

	private String bankAccountNumber;

	private Integer attemptNumber;

	private KycStatus status;

	private UUID documentId;

	private KycDocumentType documentType;

	private String fileName;

	private String contentType;

	private Long fileSize;

	private String documentHash;

	/* ================= CUSTOMER SNAPSHOT ================= */

	private String name;

	private LocalDate dateOfBirth;

	private String gender;

	private String address;

	private String mobileNumber;

	/* ================= IDENTITY ================= */

	private String aadhaarNumber;

	private String panNumber;

	private String drivingLicenseNumber;

	/* ================= BANK ================= */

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

	private VerificationActorType decidedByType;

	private String decidedBy;

	private LocalDateTime requestedDate;

	private LocalDateTime completedDate;

	private LocalDateTime verificationCreatedDate;

	private LocalDateTime verificationUpdatedDate;

	/*
	 * ========================================================= LAST CHECK RESULT
	 * =========================================================
	 */

	private UUID kycCheckResultId;

	private KycCheckType checkType;

	private KycStatus checkResult;

	private String reasonCode;

	private String reason;

	private String expectedValue;

	private String actualValue;

	private BigDecimal confidenceScore;

	private String engineName;

	private String resultJson;

	private VerificationActorType evaluatedByType;

	private String evaluatedBy;

	private Long checkResultVersion;

	private LocalDateTime checkResultCreatedDate;

	private LocalDateTime checkResultUpdatedDate;

	/*
	 * ========================================================= STATUS HISTORY
	 * =========================================================
	 */

	private UUID kycStatusHistoryId;

	private KycStatus oldStatus;

	private KycStatus newStatus;

	private String statusReasonCode;

	private String statusReason;

	private VerificationActorType changedByType;

	private String changedBy;

	private Long statusHistoryVersion;

	private LocalDateTime statusHistoryCreatedDate;

	private LocalDateTime statusHistoryUpdatedDate;
}