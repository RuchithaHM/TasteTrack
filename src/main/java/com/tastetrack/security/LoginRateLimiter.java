package com.tastetrack.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory temporary login rate limiter to mitigate brute-force attempts.
 */
public class LoginRateLimiter {
    private static final int MAX_ATTEMPTS = 5;
    private static final Duration LOCKOUT_DURATION = Duration.ofSeconds(30);

    private final Map<String, AttemptState> attempts = new ConcurrentHashMap<>();

    public synchronized boolean isLocked(String identifier) {
        String key = normalize(identifier);
        AttemptState state = attempts.get(key);
        if (state == null || state.lockedUntil == null) {
            return false;
        }
        if (Instant.now().isAfter(state.lockedUntil)) {
            attempts.remove(key);
            return false;
        }
        return true;
    }

    public synchronized long getRemainingLockSeconds(String identifier) {
        String key = normalize(identifier);
        AttemptState state = attempts.get(key);
        if (state == null || state.lockedUntil == null) {
            return 0;
        }
        long seconds = Duration.between(Instant.now(), state.lockedUntil).getSeconds();
        return Math.max(0, seconds + 1);
    }

    public synchronized void recordFailure(String identifier) {
        String key = normalize(identifier);
        AttemptState state = attempts.computeIfAbsent(key, k -> new AttemptState());
        state.failures++;
        if (state.failures >= MAX_ATTEMPTS) {
            state.lockedUntil = Instant.now().plus(LOCKOUT_DURATION);
        }
    }

    public synchronized void recordSuccess(String identifier) {
        attempts.remove(normalize(identifier));
    }

    private String normalize(String identifier) {
        return identifier == null ? "" : identifier.trim().toLowerCase();
    }

    private static final class AttemptState {
        int failures;
        Instant lockedUntil;
    }
}
