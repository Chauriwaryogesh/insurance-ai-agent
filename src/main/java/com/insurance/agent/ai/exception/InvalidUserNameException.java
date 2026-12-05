package com.insurance.agent.ai.exception;

public class InvalidUserNameException extends RuntimeException implements java.io.Serializable {

	private final long serialVersionUID = 1L;

	public InvalidUserNameException(String message) {
		super(message);
	}
}
