package com.insurance.agent.mcp.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.insurance.agent.ai.enums.KycDocumentType;
import com.insurance.agent.ai.enums.KycStatus;
import com.insurance.agent.ai.enums.VerificationActorType;
import com.insurance.agent.ai.enums.VerificationMode;
import com.insurance.agent.ai.enums.VerificationScope;

public final class CustomerModelDTO {

	private CustomerModelDTO() {
	}

	/* ================= 1. SEARCH & PROFILE ================= */

	@JsonInclude(Include.NON_NULL)
	public record CustomerDirectoryItem(String customerNumber, String fullName, String email, String customerStatus,
			Boolean isActive) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerBasicProfile(String customerNumber, String userCode, String title, String firstName,
			String middleName, String surName, Integer age, LocalDate dateOfBirth, String gender) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerAccountStatus(String customerNumber, String customerStatus, Boolean isActive,
			String deletedFlag, String smokerStatus, UUID kycCaseId, String message) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerFcuAndAudit(String customerNumber, Boolean fcuFlag, Integer fcuActivityCount,
			String createdBy, LocalDateTime createdTime, String updatedBy, LocalDateTime updatedTime) {
	}

	/* ================= 2. CONTACTS ================= */

	@JsonInclude(Include.NON_NULL)
	public record CustomerEmailInfo(String customerNumber, String primaryEmail, List<String> contactEmails,
			List<String> alternateEmails) {
	}

	@JsonInclude(Include.NON_NULL)
	public record PhoneEntry(Long contactId, String phoneCountryCode, String phoneNumber, String whatsAppNumber,
			boolean primaryContact) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerPhoneInfo(String customerNumber, List<PhoneEntry> phones) {
	}

	@JsonInclude(Include.NON_NULL)
	public record SocialChannelEntry(Long contactId, String preferredContactMethod, String instagramId,
			String facebookId, boolean primaryContact) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerSocialAndPreferenceInfo(String customerNumber, List<SocialChannelEntry> channels) {
	}

	@JsonInclude(Include.NON_NULL)
	public record EmergencyContactEntry(Long contactId, String emergencyContactName, String emergencyContactPhone,
			String emergencyContactPhoneNumber, String emergencyContactEmailAddress, boolean primaryContact) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerEmergencyContactInfo(String customerNumber, List<EmergencyContactEntry> emergencyContacts) {
	}

	/* ================= 3. ADDRESSES ================= */

	@JsonInclude(Include.NON_NULL)
	public record AddressItem(Long addressId, String addressLine1, String addressLine2, String addressLine3,
			String street, String city, String state, String zipCode, String country, boolean primaryAddress) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerPrimaryAddressInfo(String customerNumber, AddressItem primaryAddress) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerAddressesInfo(String customerNumber, List<AddressItem> addresses) {
	}

	/*
	 * ================= 4. KYC (LIGHTWEIGHT, NO byte[] CONTENT) =================
	 */

	@JsonInclude(Include.NON_NULL)
	public record KycVerificationBrief(UUID kycVerificationId, String policyNumber, VerificationScope verificationScope,
			VerificationMode verificationMode, KycStatus status, Integer attemptNumber) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerKycStatusSummary(String customerNumber, UUID kycCaseId, KycStatus overallKycStatus,
			LocalDateTime verificationDate, int totalVerifications, List<KycVerificationBrief> verifications) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerKycCounts(String customerNumber, long total, long verified, long unverified, long rejected) {
	}

	@JsonInclude(Include.NON_NULL)
	public record KycDocumentMeta(UUID kycVerificationId, UUID documentId, KycDocumentType documentType,
			String fileName, String contentType, Long fileSize, String documentHash, boolean hasDocumentContent) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerKycDocumentsInfo(String customerNumber, List<KycDocumentMeta> documents) {
	}

	@JsonInclude(Include.NON_NULL)
	public record KycDecisionItem(UUID kycVerificationId, VerificationScope verificationScope, KycStatus status,
			String finalReasonCode, String finalReason, VerificationActorType decidedByType, String decidedBy,
			LocalDateTime completedDate) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerKycDecisionInfo(String customerNumber, List<KycDecisionItem> decisions) {
	}

	@JsonInclude(Include.NON_NULL)
	public record KycIdentityItem(UUID kycVerificationId, KycDocumentType documentType, KycStatus status,
			String aadhaarNumber, String panNumber, String drivingLicenseNumber) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerKycIdentityInfo(String customerNumber, List<KycIdentityItem> identityRecords) {
	}

	@JsonInclude(Include.NON_NULL)
	public record KycBankItem(UUID kycVerificationId, KycStatus status, String bankAccountNumber, String bankIfscCode,
			String bankAccountHolderName, String bankName) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerKycBankInfo(String customerNumber, List<KycBankItem> bankRecords) {
	}

	@JsonInclude(Include.NON_NULL)
	public record KycCustomerSnapshotItem(UUID kycVerificationId, String name, LocalDate dateOfBirth, String gender,
			String address, String mobileNumber) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerKycSnapshotInfo(String customerNumber, List<KycCustomerSnapshotItem> snapshots) {
	}

	@JsonInclude(Include.NON_NULL)
	public record KycAiAuditItem(UUID kycVerificationId, String verificationEngine, String modelName,
			String engineVersion, BigDecimal aiConfidenceScore, String aiRequestId, LocalDateTime requestedDate,
			LocalDateTime completedDate, LocalDateTime createdDate, LocalDateTime updatedDate) {
	}

	@JsonInclude(Include.NON_NULL)
	public record CustomerKycAiAuditInfo(String customerNumber, List<KycAiAuditItem> auditRecords) {
	}

}
