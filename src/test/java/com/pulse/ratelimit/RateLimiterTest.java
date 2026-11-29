package com.pulse.ratelimit;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RateLimiterTest {

    private final AtomicLong now = new AtomicLong(1_000_000L);
    private final Clock clock = new Clock() {
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return Instant.ofEpochMilli(now.get()); }
    };
    private final RateLimiter limiter = new RateLimiter(clock);

    @Test
    void allowsUpToLimitThenRejectsWith429() {
        for (int i = 0; i < 3; i++) {
            limiter.check("k", 3, Duration.ofMinutes(1));
        }

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> limiter.check("k", 3, Duration.ofMinutes(1)));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
    }

    @Test
    void windowResetsAfterItExpires() {
        for (int i = 0; i < 3; i++) {
            limiter.check("k", 3, Duration.ofMinutes(1));
        }

        now.addAndGet(Duration.ofMinutes(1).toMillis());

        assertDoesNotThrow(() -> limiter.check("k", 3, Duration.ofMinutes(1)));
    }

    @Test
    void keysAreCountedSeparately() {
        for (int i = 0; i < 3; i++) {
            limiter.check("a", 3, Duration.ofMinutes(1));
        }

        assertDoesNotThrow(() -> limiter.check("b", 3, Duration.ofMinutes(1)));
    }
}
