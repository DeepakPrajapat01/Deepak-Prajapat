package com.portfolio.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.shared.exception.RateLimitExceededException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class InMemoryLoginRateLimiterTest {

	@Test
	void blocksAfterMaxFailuresAndResetsAfterWindow() {
		MutableClock clock = new MutableClock(Instant.parse("2026-12-09T00:00:00Z"));
		InMemoryLoginRateLimiter limiter = new InMemoryLoginRateLimiter(3, Duration.ofMinutes(15), clock);

		for (int i = 0; i < 3; i++) {
			limiter.checkAllowed("203.0.113.10");
			limiter.recordFailure("203.0.113.10");
		}

		assertThatThrownBy(() -> limiter.checkAllowed("203.0.113.10"))
				.isInstanceOf(RateLimitExceededException.class)
				.hasMessage("Too many login attempts. Please try again later.");

		// Different client remains unaffected
		assertThatCode(() -> limiter.checkAllowed("203.0.113.11")).doesNotThrowAnyException();

		// Advance past window
		clock.advance(Duration.ofMinutes(16));
		assertThatCode(() -> limiter.checkAllowed("203.0.113.10")).doesNotThrowAnyException();
	}

	@Test
	void resetsFailuresOnSuccess() {
		MutableClock clock = new MutableClock(Instant.parse("2026-12-09T00:00:00Z"));
		InMemoryLoginRateLimiter limiter = new InMemoryLoginRateLimiter(2, Duration.ofMinutes(15), clock);

		limiter.recordFailure("203.0.113.20");
		limiter.recordSuccess("203.0.113.20");

		limiter.recordFailure("203.0.113.20");
		assertThatCode(() -> limiter.checkAllowed("203.0.113.20")).doesNotThrowAnyException();
	}

	@Test
	void strictlyEnforcesGlobalCapacityUnderConcurrentDistinctIpBurst() throws Exception {
		MutableClock clock = new MutableClock(Instant.parse("2026-12-09T00:00:00Z"));
		int maxCapacity = 10;
		InMemoryLoginRateLimiter limiter =
				new InMemoryLoginRateLimiter(3, Duration.ofMinutes(15), maxCapacity, clock);

		// Pre-fill just below configured capacity (8 of 10)
		for (int i = 0; i < 8; i++) {
			limiter.recordFailure("198.51.100." + i);
		}
		assertThat(limiter.trackedClientCount()).isEqualTo(8);

		// Simultaneously release 12 distinct new client IPs (only 2 slots remain)
		int burstThreads = 12;
		CountDownLatch ready = new CountDownLatch(burstThreads);
		CountDownLatch start = new CountDownLatch(1);
		AtomicInteger admittedCount = new AtomicInteger();
		AtomicInteger rejectedCount = new AtomicInteger();

		try (ExecutorService executor = Executors.newFixedThreadPool(burstThreads)) {
			List<Future<?>> futures = new ArrayList<>();
			for (int i = 0; i < burstThreads; i++) {
				final String ip = "203.0.113." + i;
				futures.add(executor.submit(() -> {
					ready.countDown();
					start.await(5, TimeUnit.SECONDS);
					try {
						limiter.recordFailure(ip);
						admittedCount.incrementAndGet();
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

		assertThat(limiter.trackedClientCount()).isEqualTo(maxCapacity);
		assertThat(admittedCount.get()).isEqualTo(2);
		assertThat(rejectedCount.get()).isEqualTo(10);

		// Existing tracked client can still update its attempt state at capacity and get locked out at maxAttempts
		limiter.recordFailure("198.51.100.0");
		limiter.recordFailure("198.51.100.0");
		assertThatThrownBy(() -> limiter.checkAllowed("198.51.100.0"))
				.isInstanceOf(RateLimitExceededException.class);
		assertThat(limiter.trackedClientCount()).isEqualTo(maxCapacity);

		// After window expiry, expired entries are evicted and new clients are admitted
		clock.advance(Duration.ofMinutes(15).plusSeconds(1));
		limiter.recordFailure("192.0.2.99");
		assertThat(limiter.trackedClientCount()).isEqualTo(1);
		assertThatCode(() -> limiter.checkAllowed("192.0.2.99")).doesNotThrowAnyException();
	}

	@Test
	void rejectsNewClientsWhenAlreadyAtCapacityAndAllowsExistingClientUpdatesConcurrently() throws Exception {
		MutableClock clock = new MutableClock(Instant.parse("2026-12-09T00:00:00Z"));
		int maxCapacity = 5;
		InMemoryLoginRateLimiter limiter =
				new InMemoryLoginRateLimiter(5, Duration.ofMinutes(15), maxCapacity, clock);

		for (int i = 0; i < maxCapacity; i++) {
			limiter.recordFailure("198.51.100." + i);
		}
		assertThat(limiter.trackedClientCount()).isEqualTo(maxCapacity);

		int burstThreads = 8;
		CountDownLatch ready = new CountDownLatch(burstThreads);
		CountDownLatch start = new CountDownLatch(1);
		AtomicInteger newClientRejected = new AtomicInteger();
		AtomicInteger existingUpdated = new AtomicInteger();

		try (ExecutorService executor = Executors.newFixedThreadPool(burstThreads)) {
			List<Future<?>> futures = new ArrayList<>();
			for (int i = 0; i < 4; i++) {
				final String newIp = "203.0.113." + i;
				futures.add(executor.submit(() -> {
					ready.countDown();
					start.await(5, TimeUnit.SECONDS);
					try {
						limiter.recordFailure(newIp);
					} catch (RateLimitExceededException ex) {
						newClientRejected.incrementAndGet();
					}
					return null;
				}));
			}
			for (int i = 0; i < 4; i++) {
				futures.add(executor.submit(() -> {
					ready.countDown();
					start.await(5, TimeUnit.SECONDS);
					limiter.recordFailure("198.51.100.0");
					existingUpdated.incrementAndGet();
					return null;
				}));
			}
			assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
			start.countDown();
			for (Future<?> f : futures) {
				f.get(5, TimeUnit.SECONDS);
			}
		}

		assertThat(limiter.trackedClientCount()).isEqualTo(maxCapacity);
		assertThat(newClientRejected.get()).isEqualTo(4);
		assertThat(existingUpdated.get()).isEqualTo(4);
		// 1 initial + 4 concurrent failures = 5 (maxAttempts) -> now blocked
		assertThatThrownBy(() -> limiter.checkAllowed("198.51.100.0"))
				.isInstanceOf(RateLimitExceededException.class);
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
		public ZoneId getZone() {
			return ZoneId.of("UTC");
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return current;
		}
	}
}
