package com.insurance.agent.mcp.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Setter
@Getter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(value = Include.NON_NULL)
public class CustomerDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String action;
	private String customerNumber;
	private String email;
	private String userCode;
	private String title;
	private String firstName;
	private String middleName;
	private String surName;
	private Integer age;
	private String customerStatus;
	private LocalDate dateOfBirth;
	private String gender;
	private String createdBy;
	private LocalDateTime createdTime;
	private String updatedBy;
	private LocalDateTime updatedTime;
	private String smokerStatus;
	private Boolean isActive;
	private Boolean fcuFlag;
	private Integer fcuActivityCount;
	private String deletedFlag;
	private UUID kycCaseId;
	private List<AddressDTO> address;
	private List<ContactDTO> contacts;
	private List<KycVerificationResponseDTO> kycDocument;
	private String message;

}
