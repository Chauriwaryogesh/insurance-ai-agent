package com.insurance.agent.mcp.enums;

/**
 * Fine-grained MCP tool domains (4-8 tools per domain) to minimize Gemini input
 * tool-schema tokens on every request.
 */
public enum ToolDomain {
	CUSTOMER_PROFILE,
	CUSTOMER_CONTACT,
	CUSTOMER_KYC,
	POLICY_CORE,
	POLICY_BANK,
	POLICY_BENEFICIARY,
	PAYMENT_SUMMARY,
	PAYMENT_ATTEMPTS,
	PAYMENT_MODE,
	GENERAL,
	CLARIFY
}