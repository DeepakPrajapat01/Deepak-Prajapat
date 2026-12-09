package com.portfolio.inquiries.service;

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
 * Bounded in-memory fixed-window rate limiter for public inquiry submissions.
 * Uses a read-write lock so existing-client updates run concurrently under the read lock while
 * new-client insertions and expired-entry evictions are serialized under the write lock,
 * strictly guaranteeing that tracked clients never exceed {@code maxTrackedClients}.
 */
@Component
public class InMemoryInquiryRateLimiter implements InquiryRateLimiter {

	private static final int DEFAULT_MAX_TRACKED_CLIENTS = 10_000;

	private final int maxAttempts;
	private final Duration window;
	private final int maxTrackedClients;
	private final Clock clock;
	private final Map<String, SubmissionWindow> windows = new ConcurrentHashMap<>();
	private final ReentrantReadWriteLock capacityLock = new ReentrantReadWriteLock();

	@Autowired
	public InMemoryInquiryRateLimiter(
			@Value("${portfolio.security.rate-limit.inquiry.max-attempts:5}") int maxAttempts,
			@Value("${portfolio.security.rate-limit.inquiry.window:15m}") Duration window) {
		this(maxAttempts, window, DEFAULT_MAX_TRACKED_CLIENTS, Clock.systemUTC());
	}

	InMemoryInquiryRateLimiter(int maxAttempts, Duration window, Clock clock) {
		this(maxAttempts, window, DEFAULT_MAX_TRACKED_CLIENTS, clock);
	}

	InMemoryInquiryRateLimiter(
			int maxAttempts, Duration window, int maxTrackedClients, Clock clock) {
		this.maxAttempts = Math.max(1, maxAttempts);
		this.window = window;
		this.maxTrackedClients = Math.max(1, maxTrackedClients);
		this.clock = clock;
	}

	@Override
	public void checkAndRecordSubmission(String clientKey) {
		Instant now = clock.instant();

		// Fast path: existing tracked clients run concurrently under readLock + per-key computeIfPresent.
		capacityLock.readLock().lock();
		try {
			boolean[] handled = { false };
			windows.computeIfPresent(clientKey, (key, existing) -> {
				handled[0] = true;
				return updateExistingWindow(existing, now);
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
			SubmissionWindow existing = windows.get(clientKey);
			if (existing != null) {
				windows.put(clientKey, updateExistingWindow(existing, now));
				return;
			}

			if (windows.size() >= maxTrackedClients) {
				windows.entrySet().removeIf(entry -> now.isAfter(entry.getValue().windowExpiresAt));
			}

			if (windows.size() >= maxTrackedClients) {
				throw new RateLimitExceededException(
						"Too many inquiry submissions. Please try again later.",
						Math.max(1L, window.toSeconds()));
			}

			windows.put(clientKey, new SubmissionWindow(1, now.plus(window)));
		} finally {
			capacityLock.writeLock().unlock();
		}
	}

	private SubmissionWindow updateExistingWindow(SubmissionWindow existing, Instant now) {
		if (now.isAfter(existing.windowExpiresAt)) {
			return new SubmissionWindow(1, now.plus(window));
		}
		if (existing.count >= maxAttempts) {
			long retryAfter = Math.max(1L, Duration.between(now, existing.windowExpiresAt).toSeconds());
			throw new RateLimitExceededException(
					"Too many inquiry submissions. Please try again later.",
					retryAfter);
		}
		existing.count++;
		return existing;
	}

	int trackedClientCount() {
		return windows.size();
	}

	private static final class SubmissionWindow {
		private int count;
		private final Instant windowExpiresAt;

		private SubmissionWindow(int count, Instant windowExpiresAt) {
			this.count = count;
			this.windowExpiresAt = windowExpiresAt;
		}
	}
}
