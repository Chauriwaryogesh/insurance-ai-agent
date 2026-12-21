package com.insurance.agent.filter;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class RateLimitFilter implements Filter {

	public static final Integer LIMIT = 100;

	public static final Long WINDOW_MS = Duration.ofMinutes(1).toMillis();

	public static final Long BLOCK_MS = Duration.ofMinutes(30).toMillis();

	public static final ConcurrentHashMap<String, IpData> blockedIps = new ConcurrentHashMap<>();

	public final ConcurrentHashMap<String, AtomicInteger> map = new ConcurrentHashMap<>();

	static class IpData {
		AtomicInteger requestCount = new AtomicInteger(0);
		long windowStart;

		volatile long blockUntil;

		IpData(long now) {
			this.windowStart = now;
		}
	}

	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {

		if (log.isInfoEnabled())
			log.info("Entering for request filter");

		String ip = request.getRemoteAddr();

		long now = System.currentTimeMillis();

		IpData data = blockedIps.computeIfAbsent(ip, key -> new IpData(now));

		synchronized (data) {

			if (now < data.blockUntil) {
				HttpServletResponse res = (HttpServletResponse) response;
				res.setStatus(429);
				res.getWriter().write("To Many Request");
				res.setContentType("application/json");
				return;
			}

			if (data.blockUntil > 0) {
				data.blockUntil = 0;
				data.requestCount.set(0);
				data.windowStart = now;
			}

			if (now - data.windowStart >= WINDOW_MS) {
				data.windowStart = now;
				data.requestCount.set(0);
			}

			int andIncrement = data.requestCount.incrementAndGet();

			if (andIncrement > LIMIT) {
				HttpServletResponse res = (HttpServletResponse) response;
				data.blockUntil = now + BLOCK_MS;

				res.setStatus(429);

				res.setHeader("Retry-After", String.valueOf(Duration.ofMinutes(30).toSeconds()));

				res.setContentType("application/json");

				res.getWriter().write("{\"message\":\"IP blocked for 30 minutes\"}");

				return;
			}
		}

//		map.putIfAbsent(ip, new AtomicInteger());
//
//		if (map.get(ip).incrementAndGet() > LIMIT) {
//			HttpServletResponse re = (HttpServletResponse) response;
//			re.setStatus(429);
//			re.getWriter().write("To Many Request");
//			if(log.isInfoEnabled())
//				log.info("To Many Request Error");
//			return;
//		}
		if (log.isInfoEnabled())
			log.info("exiting for request filter");
		chain.doFilter(request, response);

	}

}
