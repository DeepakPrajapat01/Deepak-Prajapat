package com.portfolio.identity.service;

import com.portfolio.shared.exception.RateLimitExceededException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Single-instance, thread-safe in-memory fixed-window rate limiter for failed login attempts.
 * Uses a read-write lock so existing-client updates run concurrently under the read lock while
 * new-client insertions and expired-entry evictions are serialized under the write lock,
 * strictly guaranteeing that tracked clients never exceed {@code maxTrackedClients}.
 */
@Component
public class InMemoryLoginRateLimiter implements LoginRateLimiter {

	private static final int DEFAULT_MAX_TRACKED_CLIENTS = 10_000;

	private final int maxAttempts;
	private final Duration window;
	private final int maxTrackedClients;
	private final Clock clock;
	private final Map<String, AttemptWindow> attempts = new ConcurrentHashMap<>();
	private final ReentrantReadWriteLock capacityLock = new ReentrantReadWriteLock();

	@Autowired
	public InMemoryLoginRateLimiter(
			@Value("${portfolio.security.rate-limit.login.max-attempts:5}") int maxAttempts,
			@Value("${portfolio.security.rate-limit.login.window:15m}") Duration window) {
		this(maxAttempts, window, DEFAULT_MAX_TRACKED_CLIENTS, Clock.systemUTC());
	}

	InMemoryLoginRateLimiter(int maxAttempts, Duration window, Clock clock) {
		this(maxAttempts, window, DEFAULT_MAX_TRACKED_CLIENTS, clock);
	}

	InMemoryLoginRateLimiter(int maxAttempts, Duration window, int maxTrackedClients, Clock clock) {
		this.maxAttempts = Math.max(1, maxAttempts);
		this.window = window;
		this.maxTrackedClients = Math.max(1, maxTrackedClients);
		this.clock = clock;
	}

	@Override
	public void checkAllowed(String clientKey) {
		Instant now = clock.instant();
		AttemptWindow current = attempts.get(clientKey);
		if (current == null) {
			return;
		}
		synchronized (current) {
			if (now.isAfter(current.windowExpiresAt)) {
				attempts.remove(clientKey, current);
				return;
			}
			if (current.failures >= maxAttempts) {
				long retryAfter = Math.max(1L, Duration.between(now, current.windowExpiresAt).toSeconds());
				throw new RateLimitExceededException(
						"Too many login attempts. Please try again later.",
						retryAfter);
			}
		}
	}

	@Override
	public void recordFailure(String clientKey) {
		Instant now = clock.instant();

		// Fast path: existing tracked clients run concurrently under readLock + per-key computeIfPresent.
		capacityLock.readLock().lock();
		try {
			boolean[] handled = { false };
			attempts.computeIfPresent(clientKey, (key, existing) -> {
				handled[0] = true;
				if (now.isAfter(existing.windowExpiresAt)) {
					return new AttemptWindow(1, now.plus(window));
				}
				synchronized (existing) {
					existing.failures++;
					return existing;
				}
			});
			if (handled[0]) {
				return;
			}
		} finally {
			capacityLock.readLock().unlock();
		}

		// Slow path: new client insertion and global capacity/eviction check serialized under writeLock.
		capacityLock.writeLock().lock();
		try {
			AttemptWindow existing = attempts.get(clientKey);
			if (existing != null) {
				if (now.isAfter(existing.windowExpiresAt)) {
					attempts.put(clientKey, new AttemptWindow(1, now.plus(window)));
				} else {
					synchronized (existing) {
						existing.failures++;
					}
				}
				return;
			}

			if (attempts.size() >= maxTrackedClients) {
				evictExpired(now);
			}

			if (attempts.size() >= maxTrackedClients) {
				throw new RateLimitExceededException(
						"Too many login attempts. Please try again later.",
						Math.max(1L, window.toSeconds()));
			}

			attempts.put(clientKey, new AttemptWindow(1, now.plus(window)));
		} finally {
			capacityLock.writeLock().unlock();
		}
	}

	@Override
	public void recordSuccess(String clientKey) {
		attempts.remove(clientKey);
	}

	int trackedClientCount() {
		return attempts.size();
	}

	private void evictExpired(Instant now) {
		attempts.entrySet().removeIf(entry -> now.isAfter(entry.getValue().windowExpiresAt));
	}

	private static final class AttemptWindow {
		private int failures;
		private final Instant windowExpiresAt;

		private AttemptWindow(int failures, Instant windowExpiresAt) {
			this.failures = failures;
			this.windowExpiresAt = windowExpiresAt;
		}
	}
}
