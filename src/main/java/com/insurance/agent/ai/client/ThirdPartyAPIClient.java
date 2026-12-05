package com.insurance.agent.ai.client;

import java.net.URI;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.agent.mcp.response.ResponseEntity;

import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class ThirdPartyAPIClient {

	@SuppressWarnings("removal")
	private static RestTemplate restTemplate;
	private static ObjectMapper objectMapper;

	// Injecting Spring beans into static fields using setter injection
	@Autowired
	public void setRestTemplate(RestTemplate restTemplate) {
		ThirdPartyAPIClient.restTemplate = restTemplate;
	}

	@Autowired
	public void setObjectMapper(ObjectMapper objectMapper) {
		ThirdPartyAPIClient.objectMapper = objectMapper;
	}

	public static <T> ResponseEntity<T> invokeAPI(String url, HttpMethod method, Map<String, String> pathParams,
			Map<String, String> queryParams, Map<String, String> headers, Object requestBody,
			TypeReference<T> responseType, boolean removeNullParams) {

		ResponseEntity<T> response = new ResponseEntity<>();
		long startTime = System.currentTimeMillis();

		try {

			// Remove null parameters
			if (removeNullParams) {
				removeNullParameters(pathParams);
				removeNullParameters(queryParams);
			}

			// Build URL
			UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(url);

			if (queryParams != null && !queryParams.isEmpty()) {
				queryParams.forEach((key, value) -> {
					if (value != null) {
						builder.queryParam(key, value);
					}
				});
			}

			URI uri = (pathParams != null && !pathParams.isEmpty())
					? builder.buildAndExpand(pathParams).encode().toUri()
					: builder.build().encode().toUri();

			log.info("Calling Third Party API : [{}] {}", method, uri);

			// Headers
			HttpHeaders httpHeaders = new HttpHeaders();

			if (headers != null) {
				headers.forEach(httpHeaders::set);
			}

			if (!httpHeaders.containsHeader(HttpHeaders.CONTENT_TYPE)) {
				httpHeaders.setContentType(MediaType.APPLICATION_JSON);
			}

			HttpEntity<?> entity = new HttpEntity<>(requestBody, httpHeaders);

			// API Call
			org.springframework.http.ResponseEntity<String> apiResponse = restTemplate.exchange(uri, method, entity,
					String.class);

			String responseBody = apiResponse.getBody();

			if (responseBody != null && !responseBody.isBlank()) {

				JsonNode root = objectMapper.readTree(responseBody);

				// Wrapper Fields
				response.setSuccess(root.path("success").asBoolean());
				response.setStatus(root.path("status").asText());
				response.setMessage(root.path("message").asText());
				response.setStatusCode(root.path("statusCode").asInt());

				response.setPath(root.path("path").isMissingNode() || root.path("path").isNull() ? uri.toString()
						: root.path("path").asText());

				response.setTraceId(root.path("traceId").isMissingNode() || root.path("traceId").isNull()
						? apiResponse.getHeaders().getFirst("traceId")
						: root.path("traceId").asText());

				// Pagination
				if (root.has("pageNumber") && !root.get("pageNumber").isNull()) {
					response.setPageNumber(root.get("pageNumber").asInt());
				}

				if (root.has("pageSize") && !root.get("pageSize").isNull()) {
					response.setPageSize(root.get("pageSize").asInt());
				}

				if (root.has("totalElements") && !root.get("totalElements").isNull()) {
					response.setTotalElements(root.get("totalElements").asLong());
				}

				if (root.has("totalPages") && !root.get("totalPages").isNull()) {
					response.setTotalPages(root.get("totalPages").asInt());
				}

				if (root.has("lastPage") && !root.get("lastPage").isNull()) {
					response.setLastPage(root.get("lastPage").asBoolean());
				}

				// Error Messages
				if (root.has("errorMessage") && !root.get("errorMessage").isNull()) {

					List<String> errors = objectMapper.convertValue(root.get("errorMessage"),
							new TypeReference<List<String>>() {
							});

					response.setErrorMessage(errors);
				}

				// Data Parsing (Supports Object / List / Map / Any DTO)
				if (responseType != null && root.has("data") && !root.get("data").isNull()) {

					T data = objectMapper.convertValue(root.get("data"), responseType);

					response.setData(data);
				}

			} else {
				response.setSuccess(apiResponse.getStatusCode().is2xxSuccessful());
				response.setStatus(apiResponse.getStatusCode().toString());
				response.setStatusCode(apiResponse.getStatusCode().value());
				response.setMessage("Empty Response");
				response.setPath(uri.toString());
			}

		} catch (HttpStatusCodeException ex) {

			response.setSuccess(false);
			response.setStatus(ex.getStatusCode().toString());
			response.setStatusCode(ex.getStatusCode().value());

			try {

				JsonNode root = objectMapper.readTree(ex.getResponseBodyAsString());

				response.setMessage(root.path("message").asText(ex.getStatusCode().toString()));

				if (root.has("errorMessage") && !root.get("errorMessage").isNull()) {

					List<String> errors = objectMapper.convertValue(root.get("errorMessage"),
							new TypeReference<List<String>>() {
							});

					response.setErrorMessage(errors);

				} else {

					response.setErrorMessage(List.of(ex.getResponseBodyAsString()));

				}

			} catch (Exception e) {

				response.setMessage(ex.getStatusCode().toString());
				response.setErrorMessage(List.of(ex.getResponseBodyAsString()));

			}

		} catch (

		ResourceAccessException ex) {

			response.setSuccess(false);
			response.setStatus("TIMEOUT");
			response.setStatusCode(408);
			response.setMessage("Connection Timeout");
			response.setErrorMessage(List.of(ex.getMessage()));

		} catch (Exception ex) {

			log.error("Unexpected Error during API call", ex);

			response.setSuccess(false);
			response.setStatus("ERROR");
			response.setStatusCode(500);
			response.setMessage("Internal Communication Error");
			response.setErrorMessage(List.of(ex.getMessage()));

		} finally {

			response.setTimestamp(System.currentTimeMillis() - startTime);

		}

		return response;
	}

	public static <T> T extractResponse(Object data, TypeReference<T> typeReference) {
		try {
			if (data == null) {
				return null;
			}

			// If the data is a JSON String, deserialize it
			if (data instanceof String) {
				String strData = (String) data;
				if (strData.isBlank()) {
					return null;
				}
				return objectMapper.readValue(strData, typeReference);
			}

			// If the data is already parsed into a Map/List/Object by RestTemplate, convert
			// it
			return objectMapper.convertValue(data, typeReference);

		} catch (Exception ex) {
			log.error("Response Conversion Failed", ex);
			return null;
		}
	}

	/**
	 * Helper to clean nulls from maps.
	 */
	private static void removeNullParameters(Map<String, ?> map) {
		if (map == null || map.isEmpty()) {
			return;
		}
		Iterator<? extends Map.Entry<String, ?>> iterator = map.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<String, ?> entry = iterator.next();
			if (Objects.isNull(entry.getValue())) {
				iterator.remove();
			}
		}
	}
}