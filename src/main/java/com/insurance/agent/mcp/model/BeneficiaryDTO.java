package com.insurance.agent.mcp.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Data;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Data
@Getter
@Setter
@RequiredArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BeneficiaryDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/* ========== CORE ========== */
	private String beneficiaryId;
	private String policyNumber;

	private String beneficiaryName;
	private String relationship;

	/* ========== IDENTITY ========== */
	private String verificationReferenceId;
	private String identityType; // AADHAAR
	private String identityNumber; // masked
	private String identityVerificationStatus;
	private LocalDateTime identityVerifiedDate;

	/* ========== CLAIM ALLOCATION ========== */
	private BigDecimal allocationPercentage;
	private String beneficiaryStatus;

	/* ========== AUDIT ========== */
	private String createdBy;
	private LocalDateTime createdDate;
	private String updatedBy;
	private LocalDateTime updatedDate;

	private String deletedFlag;
	private String message;

}
