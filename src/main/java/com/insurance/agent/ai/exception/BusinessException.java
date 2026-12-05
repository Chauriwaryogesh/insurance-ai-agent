package com.insurance.agent.ai.exception;

import lombok.Data;

@Data
public class BusinessException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private String errorCode;
	private String applicableField;

	public BusinessException(String errorCode, String applicableField, String message) {

		super(message);
		this.errorCode = errorCode;
		this.applicableField = applicableField;
	}
}
