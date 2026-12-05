package com.insurance.agent.ai.constants;

public final class ApiConstants {

	private ApiConstants() {
	}

	// Header names
	public static final String HEADER_API_KEY = "X-API-KEY";
	public static final String HEADER_AUTHORIZATION = "Authorization";
	public static final String HEADER_CONTENT_TYPE = "Content-Type";
	public static final String HEADER_ACCEPT = "Accept";

	// Default header values
	public static final String APPLICATION_JSON = "application/json";

	// Property keys (application.properties)
	public static final String PROP_COMPLAINT_BASE_URL = "third-party.complaint-service.base-url";
	public static final String PROP_USER_BASE_URL = "third-party.user-service.base-url";
	public static final String PROP_COMPLAINT_CREATE_PATH = "third-party.complaint-service.create-path";
	public static final String PROP_USER_PROFILE_PATH = "third-party.user-service.profile-path";
	public static final String PROP_USER_CUSTOMER_PATH = "third-party.user-service.customer-path";

	// API key property names
	public static final String PROP_GLOBAL_API_KEY_NAME = "third-party.api.key.name";
	public static final String PROP_GLOBAL_API_KEY_VALUE = "third-party.api.key.value";

}
