package com.insurance.agent.mcp.enums;

import java.util.List;

/**
 * Self-describing MCP tool domains (active + future plug-and-play modules).
 * Future domains (CLAIM, SURRENDER, COMPLAINT, WORKITEM, POLICY_LOAN) consume
 * ZERO tokens until a Spring @Service bean implementing AiAgentTools is created
 * for them.
 */
public enum ToolDomain {

	DIAGNOSTIC("Policy health check, risk detection, or claim/surrender eligibility",
			List.of("policy health", "health check", "diagnose", "diagnosis", "at risk", "any risk", "any issue",
					"any problem", "eligible", "eligibility", "can i claim", "file claim", "file a claim",
					"can i surrender", "apply for surrender", "blockers", "will my policy lapse")),

	CUSTOMER_CONTACT("Customer email, phone, WhatsApp, social handles, emergency contact, and addresses",
			List.of("email", "email id", "phone", "mobile", "whatsapp", "contact", "instagram", "facebook", "social",
					"emergency", "address", "addresses", "city", "pincode", "zipcode", "street")),

	CUSTOMER_PROFILE("Customer name, age, DOB, gender, smoker status, active status, and FCU flags",
			List.of("profile", "my name", "full name", "dob", "date of birth", "birth", "age", "gender", "smoker",
					"fcu", "fraud", "account status", "usercode", "user code")),

	CUSTOMER_KYC("Customer KYC status, documents, Aadhaar/PAN/DL, rejection reasons, and KYC audit",
			List.of("kyc", "aadhaar", "aadhar", "pan", "driving license", "document", "documents", "kyc status",
					"kyc verified", "unverified", "rejected reason", "confidence score")),

	POLICY_BANK("Policy linked bank accounts, IFSC, bank verification, debit eligibility, and credit score",
			List.of("bank account", "bank accounts", "default bank", "linked bank", "ifsc", "credit score",
					"credit report", "eligible for debit", "last debit", "bank verification")),

	POLICY_BENEFICIARY("Policy beneficiaries/nominees, share allocation percentages, and beneficiary KYC",
			List.of("beneficiary", "beneficiaries", "nominee", "nominees", "allocation", "share percentage",
					"relationship")),

	POLICY_CORE("Policy details, status, dates, maturity, tenure, sum assured, premium, auto-debit, and references",
			List.of("policy", "policies", "sum assured", "maturity", "tenure", "lapse", "expiry", "expired", "premium",
					"auto debit", "autodebit", "grace period", "claim registered")),

	PAYMENT_MODE("UPI, NEFT/RTGS/IMPS bank transfer, credit/debit card (last-4), and cheque payment details",
			List.of("upi", "vpa", "utr", "neft", "rtgs", "imps", "bank transfer", "credit card", "debit card", "cheque",
					"dishonour", "bounce", "mandate")),

	PAYMENT_ATTEMPTS("Payment attempts, failed/reversed reasons, gateway IDs, wallets, and date-range transactions",
			List.of("attempt", "attempts", "failed", "failure", "reversed", "reversal", "declined", "gateway",
					"order id", "reference no", "authorization code", "wallet", "paid by", "between", "date range",
					"last month")),

	PAYMENT_SUMMARY("Payment summary, installment schedule, overdue/late fees, counts, approvals, and audit",
			List.of("payment", "payments", "paid", "unpaid", "installment", "installments", "emi", "overdue",
					"late fee", "late days", "due date", "settlement", "transaction", "txn", "approved by", "cancelled",
					"cancellation", "receipt")),

	/*
	 * ================= FUTURE PLUG-AND-PLAY MODULES (0 TOKENS UNTIL BEAN EXISTS)
	 * =================
	 */

	CLAIM("Policy claim details, claim status, claim payout, and claim documents",
			List.of("claim", "claims", "claim status", "claim number", "claim amount", "claim settlement")),

	SURRENDER("Policy surrender request, surrender value, surrender status, and payout",
			List.of("surrender", "surrender value", "surrender status", "cancel policy", "policy surrender")),

	COMPLAINT("Customer complaints, grievance tickets, escalation status, and resolution",
			List.of("complaint", "complaints", "grievance", "ticket", "escalation", "issue status")),

	WORKITEM("Workflow workitems, SLA tracking, assigned team, and pending approvals",
			List.of("workitem", "workitems", "work item", "workflow", "sla", "assigned team", "maker", "checker")),

	POLICY_LOAN("Policy loan eligibility, loan amount, interest rate, loan repayment, and outstanding balance",
			List.of("loan", "policy loan", "loan eligibility", "loan amount", "interest rate", "loan balance")),

	GENERAL("Greetings or general insurance concepts requiring no live data", List.of()),
	CLARIFY("Ambiguous query that needs a brief clarifying question from the user", List.of());

	private final String defaultDescription;
	private final List<String> defaultKeywords;

	ToolDomain(String defaultDescription, List<String> defaultKeywords) {
		this.defaultDescription = defaultDescription;
		this.defaultKeywords = defaultKeywords;
	}

	public String getDefaultDescription() {
		return defaultDescription;
	}

	public List<String> getDefaultKeywords() {
		return defaultKeywords;
	}
}