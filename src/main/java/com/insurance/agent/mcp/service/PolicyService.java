package com.insurance.agent.mcp.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.insurance.agent.ai.client.ThirdPartyAPIClient;
import com.insurance.agent.ai.exception.BusinessException;
import com.insurance.agent.mcp.model.PolicyDTO;
import com.insurance.agent.mcp.response.ResponseEntity;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PolicyService {

	private final Environment environment;

	@Cacheable(value = "policyCache", key = "#policyNumber + '-' + #fetchAllBankAccount + '-' + #fetchAllBeneficiary + '-' + #customerNumber + '-' + #bankAccountNumber + '-' + #beneficiaryNumber")
	@Retry(name = "searchPolicy", fallbackMethod = "policyServiceNotvailable")
	@CircuitBreaker(name = "searchPolicy", fallbackMethod = "policyServiceNotvailable")
	public List<PolicyDTO> searchPolicy(String policyNumber, String fetchAllBankAccount, String fetchAllBeneficiary,
			String customerNumber, String bankAccountNumber, String beneficiaryNumber, int page, int size,
			String jumpTo, String fetchAll, String token, String userCode) {

		WeakHashMap<String, String> headers = new WeakHashMap<>();
		headers.put("token", token);
		headers.put("userCode", userCode);
		headers.put("language", "en");
		headers.put("Content-Type", "application/json");

		Map<String, String> queryParam = new HashMap<>();
		if (policyNumber != null)
			queryParam.put("policyNumber", policyNumber);
		queryParam.put("fetchAllBankAccount", fetchAllBankAccount != null ? fetchAllBankAccount : "N");
		queryParam.put("fetchAllBeneficiary", fetchAllBeneficiary != null ? fetchAllBeneficiary : "N");
		if (customerNumber != null)
			queryParam.put("customerNumber", customerNumber);
		if (bankAccountNumber != null)
			queryParam.put("bankAccountNumber", bankAccountNumber);
		if (beneficiaryNumber != null)
			queryParam.put("beneficiaryNumber", beneficiaryNumber);
		queryParam.put("page", String.valueOf(page));
		queryParam.put("size", String.valueOf(size));
		if (jumpTo != null)
			queryParam.put("jumpTo", jumpTo);
		if (fetchAll != null)
			queryParam.put("fetchAll", fetchAll);

		log.debug("Calling Policy Search API with params: {}", queryParam);
		String url = environment.getProperty("PARAMETIX_POLICY_SEARCH_URL");

		ResponseEntity<List<PolicyDTO>> serviceResponse = ThirdPartyAPIClient.invokeAPI(url, HttpMethod.GET, null,
				queryParam, headers, null, new TypeReference<List<PolicyDTO>>() {
				}, false);

		if (serviceResponse.getErrorMessage() != null) {
			throw new RuntimeException("Error fetching policy data: " + serviceResponse.getErrorMessage());
		}

		List<PolicyDTO> policyResponse = ThirdPartyAPIClient.extractResponse(serviceResponse.getData(),
				new TypeReference<List<PolicyDTO>>() {
				});

		log.info("[POLICY-DEBUG] serviceResponse errorMessage={}, hasData={}",
				serviceResponse != null ? serviceResponse.getErrorMessage() : "NULL_RESPONSE",
				serviceResponse != null && serviceResponse.getData() != null);

		return policyResponse;
	}

	public List<PolicyDTO> policyServiceNotvailable(String policyNumber, String fetchAllBankAccount,
			String fetchAllBeneficiary, String customerNumber, String bankAccountNumber, String beneficiaryNumber,
			int page, int size, String jumpTo, String fetchAll, String token, String userCode, Throwable t) {

		log.error("[POLICY-FALLBACK] Failed for customer={} | exceptionType={} | message={}", customerNumber,
				t.getClass().getSimpleName(), t.getMessage(), t);

		throw new BusinessException("400", "POLICY_MCP_TOOL", "Policy Service Not available" + t.getMessage());
	}
}