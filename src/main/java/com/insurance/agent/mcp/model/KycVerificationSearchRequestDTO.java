package com.insurance.agent.mcp.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;

import com.insurance.agent.ai.enums.KycDocumentType;
import com.insurance.agent.ai.enums.KycStatus;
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
public class KycVerificationSearchRequestDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String customerNumber;

	private String policyNumber;

	private UUID kycCaseId;

	private UUID kycVerificationId;

	private UUID documentId;

	private String bankAccountNumber;

	private String name;

	private KycStatus status;

	private VerificationScope verificationScope;

	private VerificationMode verificationMode;

	private KycDocumentType documentType;

	/**
	 * Exact requested date. Example: 2026-09-19
	 */
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate date;

	private Integer attemptNumber;

	/**
	 * Pagination is zero based.
	 */
	@Builder.Default
	private Integer page = 0;

	@Builder.Default
	private Integer size = 20;

	/**
	 * Allowed: requestedDate createdDate completedDate attemptNumber status
	 * customerNumber policyNumber
	 */
	@Builder.Default
	private String sortBy = "requestedDate";

	/**
	 * ASC / DESC
	 */
	@Builder.Default
	private String sortDirection = "DESC";
}