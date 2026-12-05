package com.insurance.agent.mcp.tools;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import com.insurance.agent.mcp.enums.ToolDomain;
import com.insurance.agent.mcp.logger.McpTokenSizeLogger;
import com.insurance.agent.mcp.model.CustomerDTO;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerAccountStatus;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerBasicProfile;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerDirectoryItem;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerFcuAndAudit;
import com.insurance.agent.mcp.service.CustomerService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerProfileTool implements AiAgentTools {

	private final CustomerService customerService;
	private final McpTokenSizeLogger tokenLogger;

	@Override
	public ToolDomain getDomain() {
		return ToolDomain.CUSTOMER_PROFILE;
	}

	@Tool(name = "searchCustomerDirectory", description = "Search customer ID, name, email, and status when customerNumber is unknown.")
	public List<CustomerDirectoryItem> searchCustomerDirectory(
			@ToolParam(description = "Customer number", required = false) String customerNumber,
			@ToolParam(description = "First name", required = false) String firstName,
			@ToolParam(description = "Surname", required = false) String surName,
			@ToolParam(description = "Email", required = false) String email, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchCustomers(customerNumber, firstName, surName, email, context);
		List<CustomerDirectoryItem> result = raw.stream().map(c -> new CustomerDirectoryItem(c.getCustomerNumber(),
				buildFullName(c), c.getEmail(), c.getCustomerStatus(), c.getIsActive())).toList();
		return tokenLogger.logAndReturn("searchCustomerDirectory", start, raw, result);
	}

	@Tool(name = "getCustomerBasicProfile", description = "Get customer name, age, DOB, gender, and userCode.")
	public List<CustomerBasicProfile> getCustomerBasicProfile(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchCustomers(customerNumber, null, null, null, context);
		List<CustomerBasicProfile> result = raw.stream()
				.map(c -> new CustomerBasicProfile(c.getCustomerNumber(), c.getUserCode(), c.getTitle(),
						c.getFirstName(), c.getMiddleName(), c.getSurName(), c.getAge(), c.getDateOfBirth(),
						c.getGender()))
				.toList();
		return tokenLogger.logAndReturn("getCustomerBasicProfile", start, raw, result);
	}

	@Tool(name = "getCustomerAccountStatus", description = "Get customer account status, active/deleted flags, smokerStatus, and kycCaseId.")
	public List<CustomerAccountStatus> getCustomerAccountStatus(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchCustomers(customerNumber, null, null, null, context);
		List<CustomerAccountStatus> result = raw.stream()
				.map(c -> new CustomerAccountStatus(c.getCustomerNumber(), c.getCustomerStatus(), c.getIsActive(),
						c.getDeletedFlag(), c.getSmokerStatus(), c.getKycCaseId(), c.getMessage()))
				.toList();
		return tokenLogger.logAndReturn("getCustomerAccountStatus", start, raw, result);
	}

	@Tool(name = "getCustomerFcuRiskAndAudit", description = "Get customer FCU fraud flags and created/updated audit timestamps.")
	public List<CustomerFcuAndAudit> getCustomerFcuRiskAndAudit(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchCustomers(customerNumber, null, null, null, context);
		List<CustomerFcuAndAudit> result = raw.stream()
				.map(c -> new CustomerFcuAndAudit(c.getCustomerNumber(), c.getFcuFlag(), c.getFcuActivityCount(),
						c.getCreatedBy(), c.getCreatedTime(), c.getUpdatedBy(), c.getUpdatedTime()))
				.toList();
		return tokenLogger.logAndReturn("getCustomerFcuRiskAndAudit", start, raw, result);
	}

	private List<CustomerDTO> fetchCustomers(String customerNumber, String firstName, String surName, String email,
			ToolContext context) {
		String token = context != null ? (String) context.getContext().get("token") : null;
		String userCode = context != null ? (String) context.getContext().get("userCode") : null;
		List<CustomerDTO> result = customerService.searchCustomer(sanitize(customerNumber), sanitize(firstName),
				sanitize(surName), sanitize(email), token, userCode);
		return result == null ? Collections.emptyList() : result;
	}

	private String buildFullName(CustomerDTO c) {
		return Stream.of(c.getTitle(), c.getFirstName(), c.getMiddleName(), c.getSurName()).filter(this::hasText)
				.collect(Collectors.joining(" "));
	}

	private String sanitize(String v) {
		if (v == null) return null;
		String t = v.trim();
		return (t.isEmpty() || "null".equalsIgnoreCase(t)) ? null : t;
	}

	private boolean hasText(String v) {
		return v != null && !v.trim().isEmpty();
	}
}