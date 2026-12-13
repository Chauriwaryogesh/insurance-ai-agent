package com.insurance.agent.ai.clientInfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.insurance.agent.ai.client.ThirdPartyAPIClient;
import com.insurance.agent.ai.dto.ClientMasterResponseDTO;
import com.insurance.agent.mcp.response.ResponseEntity;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClientInformationImpl {

	private final Environment environment;

	public List<ClientMasterResponseDTO> getActiveClient(String token, String userCode) {

		WeakHashMap<String, String> headers = new WeakHashMap<>();
		headers.put("token", token);
		headers.put("userCode", userCode);
		headers.put("language", "en");
		headers.put("Content-Type", "application/json");

		Map<String, String> queryParam = new HashMap<>();
		System.out.println("Query Param Map = " + queryParam);
		String url = environment.getProperty("ACTIVE_CLIENTS");

		ResponseEntity<List<ClientMasterResponseDTO>> serviceResponse = ThirdPartyAPIClient.invokeAPI(url,
				HttpMethod.GET, null, queryParam, headers, null, new TypeReference<List<ClientMasterResponseDTO>>() {
				}, false);

		List<ClientMasterResponseDTO> customerDTOs = ThirdPartyAPIClient.extractResponse(serviceResponse.getData(),
				new TypeReference<List<ClientMasterResponseDTO>>() {
				});

		if (serviceResponse.getErrorMessage() != null) {
			throw new RuntimeException("Error fetching customer data: " + serviceResponse.getErrorMessage());
		}

		return customerDTOs;

	}

}
