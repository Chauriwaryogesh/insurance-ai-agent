package com.insurance.agent.mcp.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
import com.insurance.agent.mcp.model.PaymentsDTO;
import com.insurance.agent.mcp.model.PolicyDTO;
import com.insurance.agent.mcp.response.ResponseEntity;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.Builder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Agent-side PaymentService calling both backend payment APIs: 1)
 * PARAMETIX_SEARCH_PAYMENT_URL -> GET /payments/payment-details (returns
 * List<PolicyDTO>) 2) PARAMETIX_SEARCH_PAYMENT_TXN_URL -> GET
 * /payments/transactions (returns List<PaymentsDTO>)
 */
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

	@Builder
	public record TransactionSearchCriteria(String paymentTxnId, String transactionId, String parentTransactionId,
			String gatewayPaymentId, String referenceNo, String policyNumber, String customerNumber,
			String paymentContext, String paymentStatus, String paymentMode, String paymentDirection, String paidByType,
			String paidByReference, LocalDateTime paymentFrom, LocalDateTime paymentTo, LocalDate settlementFrom,
			LocalDate settlementTo, Integer page, Integer size) {
	}

	/**
	 * Calls GET /payments/payment-details (returns List<PolicyDTO>).
	 */
	@Cacheable(value = "paymentDetailsCache", key = "#criteria.policyNumber + '-' + #criteria.customerNumber + '-' + #criteria.paymentTxnId + '-' + #criteria.transactionId")
	@Retry(name = "getPaymentDetails", fallbackMethod = "paymentServiceNotAvailable")
	@CircuitBreaker(name = "getPaymentDetails", fallbackMethod = "paymentServiceNotAvailable")
	public List<PolicyDTO> getPaymentsDetails(PaymentSearchCriteria criteria, String token, String userCode) {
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
			if (criteria.dueDate() != null)
				queryParam.put("dueDate", criteria.dueDate().toString());
			if (criteria.paymentDate() != null)
				queryParam.put("paymentDate", criteria.paymentDate().toString());
			if (criteria.settlementDate() != null)
				queryParam.put("settlementDate", criteria.settlementDate().toString());
			putIfPresent(queryParam, "fetchAll", criteria.fetchAll());
			queryParam.put("page", String.valueOf(criteria.page() != null ? criteria.page() : 0));
			queryParam.put("size", String.valueOf(criteria.size() != null ? criteria.size() : 10));
			putIfPresent(queryParam, "jumpTo", criteria.jumpTo());
		} else {
			queryParam.put("page", "0");
			queryParam.put("size", "10");
		}

		log.debug("Calling Payment Details API with params: {}", queryParam);
		String url = environment.getProperty("PARAMETIX_SEARCH_PAYMENT_URL");

		ResponseEntity<List<PolicyDTO>> serviceResponse = ThirdPartyAPIClient.invokeAPI(url, HttpMethod.GET, null,
				queryParam, buildHeaders(token, userCode), null, new TypeReference<List<PolicyDTO>>() {
				}, false);

		if (serviceResponse.getErrorMessage() != null) {
			throw new RuntimeException("Error fetching payment details: " + serviceResponse.getErrorMessage());
		}

		return ThirdPartyAPIClient.extractResponse(serviceResponse.getData(), new TypeReference<List<PolicyDTO>>() {
		});
	}

	/**
	 * Calls GET /payments/transactions (returns List<PaymentsDTO> directly,
	 * supporting date ranges).
	 */

	@Cacheable(value = "paymentTransactionsCache", key = "#criteria.paymentTxnId + '-' + #criteria.transactionId + '-' + #criteria.parentTransactionId + '-' + #criteria.gatewayPaymentId")
	@Retry(name = "getTransactionDetails", fallbackMethod = "paymentServiceNotAvailable")
	@CircuitBreaker(name = "getTransactionDetails", fallbackMethod = "paymentServiceNotAvailable")
	public List<PaymentsDTO> getTransactionDetails(TransactionSearchCriteria criteria, String token, String userCode) {
		Map<String, String> queryParam = new HashMap<>();
		if (criteria != null) {
			putIfPresent(queryParam, "paymentTxnId", criteria.paymentTxnId());
			putIfPresent(queryParam, "transactionId", criteria.transactionId());
			putIfPresent(queryParam, "parentTransactionId", criteria.parentTransactionId());
			putIfPresent(queryParam, "gatewayPaymentId", criteria.gatewayPaymentId());
			putIfPresent(queryParam, "referenceNo", criteria.referenceNo());
			putIfPresent(queryParam, "policyNumber", criteria.policyNumber());
			putIfPresent(queryParam, "customerNumber", criteria.customerNumber());
			putIfPresent(queryParam, "paymentContext", criteria.paymentContext());
			putIfPresent(queryParam, "paymentStatus", criteria.paymentStatus());
			putIfPresent(queryParam, "paymentMode", criteria.paymentMode());
			putIfPresent(queryParam, "paymentDirection", criteria.paymentDirection());
			putIfPresent(queryParam, "paidByType", criteria.paidByType());
			putIfPresent(queryParam, "paidByReference", criteria.paidByReference());
			if (criteria.paymentFrom() != null)
				queryParam.put("paymentFrom", criteria.paymentFrom().toString());
			if (criteria.paymentTo() != null)
				queryParam.put("paymentTo", criteria.paymentTo().toString());
			if (criteria.settlementFrom() != null)
				queryParam.put("settlementFrom", criteria.settlementFrom().toString());
			if (criteria.settlementTo() != null)
				queryParam.put("settlementTo", criteria.settlementTo().toString());
			queryParam.put("page", String.valueOf(criteria.page() != null ? criteria.page() : 0));
			queryParam.put("size", String.valueOf(criteria.size() != null ? criteria.size() : 20));
		} else {
			queryParam.put("page", "0");
			queryParam.put("size", "20");
		}

		log.debug("Calling Payment Transactions API with params: {}", queryParam);
		String url = environment.getProperty("PARAMETIX_SEARCH_PAYMENT_TXN_URL");

		ResponseEntity<List<PaymentsDTO>> serviceResponse = ThirdPartyAPIClient.invokeAPI(url, HttpMethod.GET, null,
				queryParam, buildHeaders(token, userCode), null, new TypeReference<List<PaymentsDTO>>() {
				}, false);

		if (serviceResponse.getErrorMessage() != null) {
			throw new RuntimeException("Error fetching payment transactions: " + serviceResponse.getErrorMessage());
		}

		return ThirdPartyAPIClient.extractResponse(serviceResponse.getData(), new TypeReference<List<PaymentsDTO>>() {
		});
	}

	private WeakHashMap<String, String> buildHeaders(String token, String userCode) {
		WeakHashMap<String, String> headers = new WeakHashMap<>();
		headers.put("token", token);
		headers.put("userCode", userCode);
		headers.put("language", "en");
		headers.put("Content-Type", "application/json");
		return headers;
	}

	private void putIfPresent(Map<String, String> map, String key, String value) {
		if (value != null && !value.trim().isEmpty()) {
			map.put(key, value.trim());
		}
	}

	// @Cacheable(value = "paymentDetailsCache", key = "#criteria.policyNumber + '-'
	// + #criteria.customerNumber + '-' + #criteria.paymentTxnId + '-' +
	// #criteria.transactionId")
	public List<PolicyDTO> paymentServiceNotAvailable(PaymentSearchCriteria criteria, String token, String userCode,
			Throwable t) {

		log.error("Payment Service Not available: {}", t.getMessage(), t);

		throw new BusinessException("400", "Payment Tool MCP", "Payment Service Not available" + t.getMessage());
	}

}