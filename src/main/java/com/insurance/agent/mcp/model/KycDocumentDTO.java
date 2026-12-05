package com.insurance.agent.mcp.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(value = Include.NON_NULL)
public class KycDocumentDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String documentId;
	private String documentName;
	private String documentDetails;
	private String verifiedBy;
	private LocalDateTime verifiedDate;
	private String documentReason;
	private String kycStatus;
	private BigDecimal riskScore;
	private String verificationReferenceId;
	private String verificationStatus;
	private String message;

}
