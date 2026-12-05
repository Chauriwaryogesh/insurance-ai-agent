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
public class KycVerificationSearchResponseDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/* ================= CASE ================= */

	private UUID kycCaseId;

	private String customerNumber;

	private KycStatus currentKycStatus;

	private LocalDateTime kycCaseCreatedDate;

	private LocalDateTime kycCaseUpdatedDate;

	/* ================= VERIFICATION ================= */

	private UUID kycVerificationId;

	private String policyNumber;

	private KycStatus status;

	private VerificationScope verificationScope;

	private VerificationMode verificationMode;

	private Integer attemptNumber;

	/* ================= DOCUMENT ================= */

	private UUID documentId;

	private KycDocumentType documentType;

	/* ================= CUSTOMER SNAPSHOT ================= */

	private String name;

	private LocalDate dateOfBirth;

	private String gender;

	private String mobileNumber;

	private String address;

	/* ================= IDENTITY ================= */

	private String aadhaarNumber;

	private String panNumber;

	private String drivingLicenseNumber;

	/* ================= BANK ================= */

	private String bankAccountNumber;

	private String bankIfscCode;

	private String bankAccountHolderName;

	private String bankName;

	private String chequeNumber;

	private String statementNumber;

	/* ================= DECISION ================= */

	private String finalReasonCode;

	private String finalReason;

	private VerificationActorType decidedByType;

	private String decidedBy;

	/* ================= AI ================= */

	private String verificationEngine;

	private String modelName;

	private String engineVersion;

	private BigDecimal aiConfidenceScore;

	private String aiRequestId;

	/* ================= TIMELINE ================= */

	private LocalDateTime requestedDate;

	private LocalDateTime completedDate;

	private LocalDateTime createdDate;

	private LocalDateTime updatedDate;
}