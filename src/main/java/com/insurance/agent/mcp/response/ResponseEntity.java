package com.insurance.agent.mcp.response;

import java.io.Serializable;
import java.util.List;

import org.springframework.stereotype.Component;

import lombok.Data;

@Component
@Data
public class ResponseEntity<T> implements Serializable {

	private boolean success;
	private String status;
	private String message;
	private List<String> errorMessage;
	private T data;
	private int statusCode;
	private long timestamp;
	private String path;
	private String traceId;

	// ✅ PAGINATION FIELDS
	private Integer pageNumber; // current page
	private Integer pageSize; // size per page
	private Long totalElements; // total records in DB
	private Integer totalPages; // total pages
	private Boolean lastPage;

	public static <T> ResponseEntity<T> success(String message, T data) {
		ResponseEntity<T> res = new ResponseEntity<>();
		res.setSuccess(true);
		res.setStatus("SUCCESS");
		res.setMessage(message);
		res.setStatusCode(200);
		res.setData(data);
		res.setTimestamp(System.currentTimeMillis());
		return res;
	}

	public static <T> ResponseEntity<T> error(String message, int statusCode, List<String> errors) {
		ResponseEntity<T> res = new ResponseEntity<>();
		res.setSuccess(false);
		res.setStatus("FAILURE");
		res.setMessage(message);
		res.setStatusCode(statusCode);
		res.setErrorMessage(errors);
		res.setData(null);
		res.setTimestamp(System.currentTimeMillis());
		return res;
	}

}
