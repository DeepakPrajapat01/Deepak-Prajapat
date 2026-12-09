package com.portfolio.shared.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Assigns a safe correlation ID per HTTP request for structured log tracing
 * without logging headers, cookies, tokens, or request bodies.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestCorrelationFilter extends OncePerRequestFilter {

	public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
	public static final String CORRELATION_ID_MDC_KEY = "correlationId";

	private static final Logger log = LoggerFactory.getLogger(RequestCorrelationFilter.class);
	private static final Pattern SAFE_CORRELATION_ID = Pattern.compile("^[a-zA-Z0-9_-]{1,64}$");

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain)
			throws ServletException, IOException {
		String correlationId = resolveCorrelationId(request.getHeader(CORRELATION_ID_HEADER));
		MDC.put(CORRELATION_ID_MDC_KEY, correlationId);
		response.setHeader(CORRELATION_ID_HEADER, correlationId);

		long startNanos = System.nanoTime();
		try {
			filterChain.doFilter(request, response);
		} finally {
			long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
			log.debug(
					"Completed {} {} with status={} in {}ms",
					request.getMethod(),
					request.getRequestURI(),
					response.getStatus(),
					durationMs);
			MDC.remove(CORRELATION_ID_MDC_KEY);
		}
	}

	private String resolveCorrelationId(String incomingHeader) {
		if (incomingHeader != null && SAFE_CORRELATION_ID.matcher(incomingHeader).matches()) {
			return incomingHeader;
		}
		return UUID.randomUUID().toString();
	}
}
