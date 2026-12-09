package com.portfolio.identity.service;

/**
 * Abstraction for login rate limiting so the in-memory implementation
 * can be replaced by a distributed limiter (e.g., Redis) in multi-instance deployments.
 */
public interface LoginRateLimiter {

	void checkAllowed(String clientKey);

	void recordFailure(String clientKey);

	void recordSuccess(String clientKey);
}
