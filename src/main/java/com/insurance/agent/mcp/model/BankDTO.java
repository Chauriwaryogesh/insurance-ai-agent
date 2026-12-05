package com.insurance.agent.mcp.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BankDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/* ========== CORE ========== */
	private Long bankId;
	private String bankAccountNumber;
	private String policyNumber;

	private String accountHolderName;
	private String bankName;
	private String ifscCode;
	private String accountType;

	/* ========== VERIFICATION ========== */
	private String kycStatus;
	private String verificationReferenceId;
	private String verificationStatus;
	private Integer verificationAttempts;
	private LocalDateTime lastVerifiedDate;

	/* ========== PAYMENT ========== */
	private Boolean defaultAccount;
	private String paymentMode;
	private LocalDateTime lastDebitDate;

	/* ========== FLAGS & AUDIT ========== */
	private String status;
	private String deletedFlag;
	private String createdBy;
	private LocalDateTime createdDate;
	private String updatedBy;
	private LocalDateTime updatedDate;

	/* ========== UI / DERIVED ========== */
	private Boolean eligibleForDebit;
	private String maskedAccountNumber;
	private String uiVerificationMessage;

	private String message;
	private List<String> ifscCodes;

	private String upiId;
	public String action;
	public Object debitCardNumber;
	public String creditCardNumber;
	public String cardExpiry;
	public String cardCVV;
	public Object chequeNumber;
	public Object chequeDate;
	public String customerNumber;
	protected Integer creditScore;
	protected String creditAgency;
	protected String creditReportStatus;
	protected String creditReportReferenceId;

}
