package com.insurance.agent.ai.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Data
@AllArgsConstructor
@RequiredArgsConstructor
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(value = Include.NON_NULL)
public class ClientMasterResponseDTO {
	
	private static final long serialVersionUID = 1L;

	private Long id;
	private String clientCode;
	private String companyName;
	private String legalName;
	private String shortName;
	private String displayName;

	private String companyType;
	private String industryType;

	private String registrationNumber;
	private LocalDate incorporationDate;
	private LocalDate registrationDate;

	private String contractNumber;
	private String contractType;
	private LocalDate contractStartDate;
	private LocalDate contractEndDate;
	private LocalDate contractRenewalDate;

	private String primaryContactName;
	private String primaryContactDesignation;
	private String primaryContactEmail;
	private String primaryContactPhone;

	private String registeredAddress;
	private String officeAddress;
	private String city;
	private String state;
	private String country;
	private String postalCode;

	private String timezone;
	private String currencyCode;

	private String billingContactName;
	private String billingEmail;
	private String billingPhone;
	private String billingAddress;

	private String logoUrl;
	private String websiteUrl;

	private Boolean enableNotifications;
	private Boolean enableEmail;
	private Boolean enableSms;
	private Boolean enablePushNotification;
	private Boolean enableTwoFactorAuth;
	private Boolean enableAuditLogging;
	private Boolean enableDocumentUpload;
	private Boolean enablePayment;
	private Boolean enableOcr;
	private Boolean enableAi;

	private String authenticationType;
	private Boolean ssoEnabled;
	private String ssoProvider;

	private Integer sessionTimeoutMinutes;
	private Integer passwordExpiryDays;
	private Integer maxLoginAttempts;

	private Boolean active;
	private Boolean deleted;
	private String status;
	private Boolean suspended;
	private String suspensionReason;

	private String createdBy;
	private LocalDateTime createdDate;
	private String updatedBy;
	private LocalDateTime updatedDate;

	private String remarks;

	// getters & setters
}
