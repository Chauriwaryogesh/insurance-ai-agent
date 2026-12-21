package com.insurance.agent.filter;

import java.io.IOException;
import java.util.UUID;

import org.hibernate.annotations.Comment;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
@Comment("Request Filter class")
public class RequestFilter extends OncePerRequestFilter {

	private static final String CORRELATION_ID = "correlationId";
	private static final String CORRELATION_HEADER = "X-Correlation-ID";

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		String correlationId = resolveRelationId(request);

		long startTime = System.nanoTime();

		MDC.put(CORRELATION_ID, correlationId);
		
		response.setHeader(CORRELATION_HEADER, correlationId);

		try {
			filterChain.doFilter(request, response);

		} finally {
			long durationMs = (System.nanoTime() - startTime) / 1_000_000;

			int status = response.getStatus();

			if(log.isInfoEnabled())
			log.info("HTTP_ACCESS correlationId={} method={} uri={} status={} durationMs={}", correlationId,
					request.getMethod(), request.getRequestURI(), status, durationMs);

			MDC.remove(CORRELATION_ID);
		}

	}

	protected String resolveRelationId(HttpServletRequest request) {

		String correlationHeader = request.getHeader(CORRELATION_HEADER);

		if (correlationHeader != null && correlationHeader.matches("[a-zA-Z0-9._-]{1,100}")) {
			return correlationHeader;
		}
		return UUID.randomUUID().toString();

	}

}
