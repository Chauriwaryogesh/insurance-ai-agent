package com.insurance.agent.mcp.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.insurance.agent.ai.client.ThirdPartyAPIClient;
import com.insurance.agent.ai.exception.BusinessException;
import com.insurance.agent.mcp.model.CustomerDTO;
import com.insurance.agent.mcp.response.ResponseEntity;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomerService {

	private final Environment environment;

	@Retry(name = "searchCustomer", fallbackMethod = "customerServiceNotAvailable")
	@CircuitBreaker(name = "searchCustomer", fallbackMethod = "customerServiceNotAvailable")
	public List<CustomerDTO> searchCustomer(String customerNumber, String firstName, String surName, String email,
			String token, String userCode) {

		WeakHashMap<String, String> headers = new WeakHashMap<>();
		headers.put("token", token);
		headers.put("userCode", userCode);
		headers.put("language", "en");
		headers.put("Content-Type", "application/json");

		Map<String, String> queryParam = new HashMap<>();
		if (customerNumber != null)
			queryParam.put("customerNumber", customerNumber);
		if (firstName != null)
			queryParam.put("firstName", firstName);
		if (surName != null)
			queryParam.put("surName", surName);
		if (email != null)
			queryParam.put("email", email);
		queryParam.put("size", "10");
		queryParam.put("page", "0");
		System.out.println("Customer Number = " + customerNumber);
		System.out.println("Query Param Map = " + queryParam);
		String url = environment.getProperty("PARAMETIX_SEARCH_CUSTOMER_URL");

		ResponseEntity<List<CustomerDTO>> serviceResponse = ThirdPartyAPIClient.invokeAPI(url, HttpMethod.GET, null,
				queryParam, headers, null, new TypeReference<List<CustomerDTO>>() {
				}, false);

		List<CustomerDTO> customerDTO = ThirdPartyAPIClient.extractResponse(serviceResponse.getData(),
				new TypeReference<List<CustomerDTO>>() {
				});

		if (serviceResponse.getErrorMessage() != null) {
			throw new RuntimeException("Error fetching customer data: " + serviceResponse.getErrorMessage());
		}

		return customerDTO;

	}

	public List<CustomerDTO> customerServiceNotAvailable(String customerNumber, String firstName, String surName,
			String email, String token, String userCode, Throwable t) {

		throw new BusinessException("400", "Customer Tool MCP Failed", "Customer Services Not available");

	}

}
