
package com.insurance.agent.mcp.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreditCardPaymentDetailsDTO {

	private Long id;
	private Long paymentAttemptId;
	private Long paymentDetailsId;
	private String cardHolderName;

	// Request-only PAN. Tokenize with the payment gateway; never log this value.
	@JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
	private String cardNumber;

	// Request-only CVV/CVC. Use only for authorization, then discard; never
	// persist.
	@JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
	private String cvv;

	private String cardLastFour;
	private Integer expiryMonth;
	private Integer expiryYear;
	private String cardBrand;
	private String cardNetwork;
	private String issuingBank;
	private String issuerCountryCode;
	private String gatewayCardToken;
	private String authorizationCode;
	private String networkTransactionId;
	private String providerReference;
	private String threeDsTransactionId;
	private String threeDsStatus;
	private String electronicCommerceIndicator;
	private String providerResponseCode;
	private String providerResponseMessage;
	private String cardPresentFlag;

}
