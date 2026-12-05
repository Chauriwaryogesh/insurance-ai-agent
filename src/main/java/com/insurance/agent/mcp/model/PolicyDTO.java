package com.insurance.agent.mcp.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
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
public class PolicyDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/* ===== ACTION ===== */
	private String action; // CREATE / UPDATE

	/* ========== CORE POLICY ========== */
	private String policyNumber;
	private String policyName;
	private String productCode;
	private String policyType;
	private String policyStatus;
	private String policyCompany;
	private String policyChannel;

	/* ========== CUSTOMER ========== */
	private String customerNumber;
	private String customerName;
	private String customerEmail;

	/* ========== DATES ========== */
	private LocalDate policyIssueDate;
	private LocalDate policyStartDate;
	private LocalDate policyEndDate;
	private LocalDate maturityDate;
	private LocalDate lastLapseDate;

	/* ========== TENURE & PAYMENT ========== */
	private String paymentFrequency;
	private Integer policyTenureYears;
	private Integer policyTenureMonths;
	private Integer totalInstallments;

	/* ========== FINANCIAL ========== */
	private String currencyCode;
	private BigDecimal totalPolicyValue;
	private BigDecimal sumAssured;
	private BigDecimal installmentAmount;
	private BigDecimal totalPremiumAmount;
	private BigDecimal paidAmount;
	private BigDecimal unpaidAmount;
	private Integer paidInstallments;
	private Integer unpaidInstallments;

	/* ========== PREMIUM DUE ========== */
	private LocalDate firstPremiumDueDate;
	private LocalDate lastPremiumDueDate;
	private Integer gracePeriodDays;
	private Boolean autoDebitEnabled;

	/* ========== FLAGS ========== */
	private Boolean claimRegistered;
	private Boolean surrenderRegistered;

	/* ========== RISK ========== */
	private String smokerStatus;
	private String fcuStatus;
	private String kycStatus;

	/* ========== CHILD OBJECTS ========== */
	private List<BankDTO> bankAccounts;
	private List<BeneficiaryDTO> beneficiaries;
	private List<String> workitemDetails;
	private List<String> surrednerDetails;
	private List<String> claimDetails;
	private List<String> complantDetails;

	// Payments
	private List<PaymentsDTO> payments;

	/* ========== AUDIT ========== */
	private String deletedFlag;
	private String createdBy;
	private LocalDateTime createdDate;
	private String updatedBy;
	private LocalDateTime updatedDate;

	/* ========== TRANSIENT / UI ========== */
	private Boolean premiumOverdue;
	private Boolean policyExpired;
	private Integer remainingPolicyDays;
	private BigDecimal remainingPremiumAmount;
	private String displayPolicyStatus;
	private String paymentCycleLabel;

	private String message;

	private String policyRequestNumber;
	private String policyRaisedContext;

}
