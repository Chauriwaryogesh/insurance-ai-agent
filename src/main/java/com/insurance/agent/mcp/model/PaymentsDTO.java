package com.insurance.agent.mcp.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentsDTO {

	private Long paymentId;

	@NotBlank(message = "Customer Number cannot be blank")
	private String customerNumber;

	@NotBlank(message = "Policy Number cannot be blank")
	private String policyNumber;

	private String sourceSystem;
	private String remarks;

	private String createdBy;
	private LocalDateTime createdTime;

	// One policy payment plan -> multiple installments / payouts
	private List<PaymentDetailsDTO> paymentDetails = new ArrayList<>();
}