package com.portfolio.identity.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * Resolves the client identifier for rate limiting without trusting arbitrary
 * client-supplied X-Forwarded-For headers.
 */
@Component
public class ClientIpResolver {

	public String resolve(HttpServletRequest request) {
		String remoteAddr = request.getRemoteAddr();
		return (remoteAddr == null || remoteAddr.isBlank()) ? "unknown" : remoteAddr;
	}
}
