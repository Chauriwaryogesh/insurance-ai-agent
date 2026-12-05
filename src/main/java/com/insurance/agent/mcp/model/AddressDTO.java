package com.insurance.agent.mcp.model;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(value = Include.NON_NULL)
public class AddressDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long addressId;
	private String addressLine1;
	private String addressLine2;
	private String addressLine3;
	private String street;
	private String city;
	private String state;
	private String zipCode;
	private String country;
	private boolean primaryAddress;

}
