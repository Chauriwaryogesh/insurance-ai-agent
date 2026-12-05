package com.insurance.agent.mcp.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.insurance.agent.ai.client.ThirdPartyAPIClient;
import com.insurance.agent.mcp.model.PolicyDTO;
import com.insurance.agent.mcp.response.ResponseEntity;

import lombok.Builder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

	private final Environment environment;

	@Builder
	public record PaymentSearchCriteria(String policyNumber, String customerNumber, String paymentTxnId,
			String transactionId, String paidByType, String paidByReference, String paymentDirection,
			String paymentContext, String paymentStatus, String paymentMode, String accountNumber,
			String gatewayPaymentId, String referenceNo, String chequeNumber, String parentTransactionId,
			String approvedBy, LocalDate dueDate, LocalDateTime paymentDate, LocalDate settlementDate, String fetchAll,
			Integer page, Integer size, String jumpTo) {
	}

	public List<PolicyDTO> getPaymentsDetails(PaymentSearchCriteria criteria, String token, String userCode) {

		WeakHashMap<String, String> headers = new WeakHashMap<>();
		headers.put("token", token);
		headers.put("userCode", userCode);
		headers.put("language", "en");
		headers.put("Content-Type", "application/json");

		Map<String, String> queryParam = new HashMap<>();
		if (criteria != null) {
			putIfPresent(queryParam, "policyNumber", criteria.policyNumber());
			putIfPresent(queryParam, "customerNumber", criteria.customerNumber());
			putIfPresent(queryParam, "paymentTxnId", criteria.paymentTxnId());
			putIfPresent(queryParam, "transactionId", criteria.transactionId());
			putIfPresent(queryParam, "paidByType", criteria.paidByType());
			putIfPresent(queryParam, "paidByReference", criteria.paidByReference());
			putIfPresent(queryParam, "paymentDirection", criteria.paymentDirection());
			putIfPresent(queryParam, "paymentContext", criteria.paymentContext());
			putIfPresent(queryParam, "paymentStatus", criteria.paymentStatus());
			putIfPresent(queryParam, "paymentMode", criteria.paymentMode());
			putIfPresent(queryParam, "accountNumber", criteria.accountNumber());
			putIfPresent(queryParam, "gatewayPaymentId", criteria.gatewayPaymentId());
			putIfPresent(queryParam, "referenceNo", criteria.referenceNo());
			putIfPresent(queryParam, "chequeNumber", criteria.chequeNumber());
			putIfPresent(queryParam, "parentTransactionId", criteria.parentTransactionId());
			putIfPresent(queryParam, "approvedBy", criteria.approvedBy());
			if (criteria.dueDate() != null) {
				queryParam.put("dueDate", criteria.dueDate().toString());
			}
			if (criteria.paymentDate() != null) {
				queryParam.put("paymentDate", criteria.paymentDate().toString());
			}
			if (criteria.settlementDate() != null) {
				queryParam.put("settlementDate", criteria.settlementDate().toString());
			}
			putIfPresent(queryParam, "fetchAll", criteria.fetchAll());
			queryParam.put("page", String.valueOf(criteria.page() != null ? criteria.page() : 0));
			queryParam.put("size", String.valueOf(criteria.size() != null ? criteria.size() : 10));
			putIfPresent(queryParam, "jumpTo", criteria.jumpTo());
		} else {
			queryParam.put("page", "0");
			queryParam.put("size", "10");
		}

		log.debug("Calling Payment Search API with params: {}", queryParam);
		String url = environment.getProperty("PARAMETIX_SEARCH_PAYMENT_URL");

		ResponseEntity<List<PolicyDTO>> serviceResponse = ThirdPartyAPIClient.invokeAPI(url, HttpMethod.GET, null,
				queryParam, headers, null, new TypeReference<List<PolicyDTO>>() {
				}, false);

		if (serviceResponse.getErrorMessage() != null) {
			throw new RuntimeException("Error fetching payment data: " + serviceResponse.getErrorMessage());
		}

		return ThirdPartyAPIClient.extractResponse(serviceResponse.getData(), new TypeReference<List<PolicyDTO>>() {
		});
	}

	private void putIfPresent(Map<String, String> map, String key, String value) {
		if (value != null && !value.trim().isEmpty()) {
			map.put(key, value.trim());
		}
	}
}