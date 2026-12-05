package com.insurance.agent.ai.enums;

public enum PaymentModeEnum {

	UPI("UPI"), BANK_TRANSFER("BANK_TRANSFER"), CREDIT_CARD("CREDIT_CARD"), DEBIT_CARD("DEBIT_CARD"), CHEQUE("CHEQUE"),
	NET_BANKING("NET_BANKING"), WALLET("WALLET"), OTHER("OTHER");

	private String paymentMethod;

	private PaymentModeEnum(String paymentMethod) {
		this.paymentMethod = paymentMethod;
		// TODO Auto-generated constructor stub
	}

	public String getPaymentMethod() {
		return paymentMethod;
	}

}
