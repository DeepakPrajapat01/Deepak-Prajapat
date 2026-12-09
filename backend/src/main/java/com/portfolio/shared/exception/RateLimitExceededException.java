package com.portfolio.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when an abuse-prone endpoint exceeds its allowed request rate.
 */
public class RateLimitExceededException extends DomainException {

	private final long retryAfterSeconds;

	public RateLimitExceededException(String safeMessage, long retryAfterSeconds) {
		super(HttpStatus.TOO_MANY_REQUESTS, "rate-limit-exceeded", safeMessage);
		this.retryAfterSeconds = Math.max(1L, retryAfterSeconds);
	}

	public long getRetryAfterSeconds() {
		return retryAfterSeconds;
	}
}
