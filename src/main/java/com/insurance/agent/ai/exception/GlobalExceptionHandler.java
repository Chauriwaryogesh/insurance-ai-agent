package com.insurance.agent.ai.exception;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.insurance.agent.mcp.response.ResponseEntity;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private <T> ResponseEntity<T> buildErrorResponse(String message, HttpStatus status, HttpServletRequest request,
			Exception e) {

		ResponseEntity<T> response = new ResponseEntity<>();

		response.setSuccess(false);
		response.setStatus("FAILED");
		response.setMessage(message);
		response.setErrorMessage(List.of(message));
		response.setStatusCode(status.value());
		response.setTimestamp(System.currentTimeMillis());

		if (request != null) {
			response.setPath(request.getRequestURI());
		}

		return response;
	}

	@ExceptionHandler(InvalidCustomerNumberException.class)
	public ResponseEntity<Void> handleInvalidCustomerNumber(InvalidCustomerNumberException ex,
			HttpServletRequest request) {

		return buildErrorResponse(ex.getMessage(), HttpStatus.BAD_REQUEST, request, ex);
	}

	@ExceptionHandler(RuntimeException.class)
	public ResponseEntity<Void> runtimeException(RuntimeException ex, HttpServletRequest request) {

		return buildErrorResponse(ex.getMessage(), HttpStatus.BAD_REQUEST, request, ex);
	}

	@ExceptionHandler(InvalidUserNameException.class)
	public ResponseEntity<Void> handleInvalidUserName(InvalidUserNameException ex, HttpServletRequest request) {

		return buildErrorResponse(ex.getMessage(), HttpStatus.BAD_REQUEST, request, ex);
	}

	// ==========================================================
	// UNAUTHORIZED (401)
	// ==========================================================

	@ExceptionHandler(UnauthorizedException.class)
	public ResponseEntity<Void> handleUnauthorizedException(UnauthorizedException ex, HttpServletRequest request) {

		return buildErrorResponse(ex.getMessage(), HttpStatus.UNAUTHORIZED, request, ex);
	}

	// ==========================================================
	// FORBIDDEN (403)
	// ==========================================================

	@ExceptionHandler(ForbiddenException.class)
	public ResponseEntity<Void> handleForbiddenException(ForbiddenException ex, HttpServletRequest request) {

		return buildErrorResponse(ex.getMessage(), HttpStatus.FORBIDDEN, request, ex);
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<Void> handleResourceNotFoundException(ResourceNotFoundException ex,
			HttpServletRequest request) {

		return buildErrorResponse(ex.getMessage(), HttpStatus.NOT_FOUND, request, ex);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, String>> handleValidationErrors(MethodArgumentNotValidException ex,
			HttpServletRequest request) {

		Map<String, String> errors = new HashMap<>();

		ex.getBindingResult().getFieldErrors()
				.forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));

		ResponseEntity<Map<String, String>> response = new ResponseEntity<>();

		response.setSuccess(false);
		response.setStatus("FAILED");
		response.setMessage("Validation Failed");
		response.setErrorMessage(List.of("Validation Failed"));
		response.setStatusCode(HttpStatus.BAD_REQUEST.value());
		response.setTimestamp(System.currentTimeMillis());
		response.setPath(request.getRequestURI());
		response.setData(errors);

		return response;
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Void> handleException(Exception ex, HttpServletRequest request) {

		ex.printStackTrace();

		return buildErrorResponse("Internal Server Error", HttpStatus.INTERNAL_SERVER_ERROR, request, ex);
	}
	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<Void> handleBusinessException(BusinessException ex, HttpServletRequest request) {
		return buildErrorResponse(ex.getMessage(), HttpStatus.BAD_REQUEST, null, ex);
	}
}
