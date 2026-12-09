package com.portfolio.inquiries.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.shared.exception.RateLimitExceededException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class InMemoryInquiryRateLimiterTest {

	@Test
	void enforcesFixedWindowLimitAndResetsAfterExpiry() {
		MutableClock clock = new MutableClock(Instant.parse("2026-12-09T10:00:00Z"));
		InMemoryInquiryRateLimiter limiter =
				new InMemoryInquiryRateLimiter(2, Duration.ofMinutes(15), clock);

		limiter.checkAndRecordSubmission("203.0.113.10");
		limiter.checkAndRecordSubmission("203.0.113.10");

		assertThatThrownBy(() -> limiter.checkAndRecordSubmission("203.0.113.10"))
				.isInstanceOf(RateLimitExceededException.class)
				.satisfies(ex -> assertThat(((RateLimitExceededException) ex).getRetryAfterSeconds())
						.isEqualTo(900L));

		// Different client IP is unaffected
		limiter.checkAndRecordSubmission("203.0.113.11");

		// Advance past window expiry
		clock.advance(Duration.ofMinutes(15).plusSeconds(1));
		limiter.checkAndRecordSubmission("203.0.113.10");
	}

	@Test
	void failsClosedWhenCapacityReachedAndEvictsExpiredEntries() {
		MutableClock clock = new MutableClock(Instant.parse("2026-12-09T10:00:00Z"));
		InMemoryInquiryRateLimiter limiter =
				new InMemoryInquiryRateLimiter(5, Duration.ofMinutes(15), 3, clock);

		limiter.checkAndRecordSubmission("198.51.100.1");
		limiter.checkAndRecordSubmission("198.51.100.2");
		limiter.checkAndRecordSubmission("198.51.100.3");
		assertThat(limiter.trackedClientCount()).isEqualTo(3);

		// Capacity exhausted with active windows -> new client fails closed (no unbounded growth)
		assertThatThrownBy(() -> limiter.checkAndRecordSubmission("198.51.100.4"))
				.isInstanceOf(RateLimitExceededException.class);
		assertThat(limiter.trackedClientCount()).isEqualTo(3);

		// Existing client can still consume within its remaining quota
		limiter.checkAndRecordSubmission("198.51.100.1");

		// After expiry, expired entries are evicted so new clients are accepted
		clock.advance(Duration.ofMinutes(15).plusSeconds(1));
		limiter.checkAndRecordSubmission("198.51.100.4");
		assertThat(limiter.trackedClientCount()).isEqualTo(1);
	}

	@Test
	void enforcesExactLimitUnderConcurrentSameIpAndDifferentIpRequests() throws Exception {
		MutableClock clock = new MutableClock(Instant.parse("2026-12-09T10:00:00Z"));
		InMemoryInquiryRateLimiter limiter =
				new InMemoryInquiryRateLimiter(5, Duration.ofMinutes(15), 100, clock);

		int sameIpThreads = 12;
		CountDownLatch ready = new CountDownLatch(sameIpThreads);
		CountDownLatch start = new CountDownLatch(1);
		AtomicInteger allowedCount = new AtomicInteger();
		AtomicInteger rejectedCount = new AtomicInteger();

		try (ExecutorService executor = Executors.newFixedThreadPool(sameIpThreads)) {
			List<Future<?>> futures = new ArrayList<>();
			for (int i = 0; i < sameIpThreads; i++) {
				futures.add(executor.submit(() -> {
					ready.countDown();
					start.await(5, TimeUnit.SECONDS);
					try {
						limiter.checkAndRecordSubmission("203.0.113.50");
						allowedCount.incrementAndGet();
					} catch (RateLimitExceededException ex) {
						rejectedCount.incrementAndGet();
					}
					return null;
				}));
			}
			assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
			start.countDown();
			for (Future<?> f : futures) {
				f.get(5, TimeUnit.SECONDS);
			}
		}

		assertThat(allowedCount.get()).isEqualTo(5);
		assertThat(rejectedCount.get()).isEqualTo(7);

		// Concurrent requests from distinct IPs all succeed within capacity
		int distinctIpThreads = 10;
		CountDownLatch distinctReady = new CountDownLatch(distinctIpThreads);
		CountDownLatch distinctStart = new CountDownLatch(1);
		AtomicInteger distinctAllowed = new AtomicInteger();

		try (ExecutorService executor = Executors.newFixedThreadPool(distinctIpThreads)) {
			List<Future<?>> futures = new ArrayList<>();
			for (int i = 0; i < distinctIpThreads; i++) {
				final String ip = "203.0.114." + i;
				futures.add(executor.submit(() -> {
					distinctReady.countDown();
					distinctStart.await(5, TimeUnit.SECONDS);
					limiter.checkAndRecordSubmission(ip);
					distinctAllowed.incrementAndGet();
					return null;
				}));
			}
			assertThat(distinctReady.await(5, TimeUnit.SECONDS)).isTrue();
			distinctStart.countDown();
			for (Future<?> f : futures) {
				f.get(5, TimeUnit.SECONDS);
			}
		}

		assertThat(distinctAllowed.get()).isEqualTo(distinctIpThreads);
	}

	@Test
	void strictlyEnforcesGlobalCapacityUnderConcurrentDistinctIpBurst() throws Exception {
		MutableClock clock = new MutableClock(Instant.parse("2026-12-09T10:00:00Z"));
		int maxCapacity = 10;
		InMemoryInquiryRateLimiter limiter =
				new InMemoryInquiryRateLimiter(5, Duration.ofMinutes(15), maxCapacity, clock);

		// Pre-fill just below configured capacity (8 of 10)
		for (int i = 0; i < 8; i++) {
			limiter.checkAndRecordSubmission("198.51.100." + i);
		}
		assertThat(limiter.trackedClientCount()).isEqualTo(8);

		// Simultaneously release 12 distinct new client IPs (only 2 slots remain)
		int burstThreads = 12;
		CountDownLatch ready = new CountDownLatch(burstThreads);
		CountDownLatch start = new CountDownLatch(1);
		AtomicInteger admitted = new AtomicInteger();
		AtomicInteger rejected = new AtomicInteger();

		try (ExecutorService executor = Executors.newFixedThreadPool(burstThreads)) {
			List<Future<?>> futures = new ArrayList<>();
			for (int i = 0; i < burstThreads; i++) {
				final String ip = "203.0.115." + i;
				futures.add(executor.submit(() -> {
					ready.countDown();
					start.await(5, TimeUnit.SECONDS);
					try {
						limiter.checkAndRecordSubmission(ip);
						admitted.incrementAndGet();
					} catch (RateLimitExceededException ex) {
						rejected.incrementAndGet();
					}
					return null;
				}));
			}
			assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
			start.countDown();
			for (Future<?> f : futures) {
				f.get(5, TimeUnit.SECONDS);
			}
		}

		assertThat(admitted.get()).isEqualTo(2);
		assertThat(rejected.get()).isEqualTo(10);
		assertThat(limiter.trackedClientCount()).isEqualTo(maxCapacity);

		// Existing client can still use its remaining attempts while map is at capacity
		limiter.checkAndRecordSubmission("198.51.100.0");

		// Expired-entry eviction frees capacity for new clients
		clock.advance(Duration.ofMinutes(15).plusSeconds(1));
		limiter.checkAndRecordSubmission("203.0.116.1");
		assertThat(limiter.trackedClientCount()).isEqualTo(1);
	}

	private static final class MutableClock extends Clock {
		private Instant current;

		private MutableClock(Instant initial) {
			this.current = initial;
		}

		private void advance(Duration duration) {
			this.current = this.current.plus(duration);
		}

		@Override
		public ZoneOffset getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(java.time.ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return current;
		}
	}
}
