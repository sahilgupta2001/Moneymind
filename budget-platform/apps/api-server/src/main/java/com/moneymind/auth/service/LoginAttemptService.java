package com.moneymind.auth.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory brute-force protection for the login endpoint.
 *
 * After {@link #MAX_ATTEMPTS} consecutive failed logins for the same email, that
 * email is locked out for {@link #LOCK_WINDOW_MS}. A successful login (or
 * {@value #LOCK_WINDOW_MS} ms of silence) clears the counter. Keyed by email so a
 * single account cannot be password-sprayed regardless of source IP.
 *
 * <p>This is process-local state. It is sufficient for a single-instance
 * deployment; a multi-instance deployment should back this with Redis instead.
 */
@Service
public class LoginAttemptService {

    static final int MAX_ATTEMPTS = 5;
    static final long LOCK_WINDOW_MS = 15 * 60 * 1000L; // 15 minutes

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    private static final class Attempt {
        int count;
        long lastFailureAt;
    }

    private static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    /** True if the email is currently locked out due to too many recent failures. */
    public boolean isBlocked(String email) {
        Attempt a = attempts.get(normalize(email));
        if (a == null) {
            return false;
        }
        boolean expired = System.currentTimeMillis() - a.lastFailureAt >= LOCK_WINDOW_MS;
        return a.count >= MAX_ATTEMPTS && !expired;
    }

    /** Record a failed login attempt, resetting the counter if the window has elapsed. */
    public void recordFailure(String email) {
        String key = normalize(email);
        attempts.compute(key, (k, existing) -> {
            long now = System.currentTimeMillis();
            Attempt a = existing;
            if (a == null || now - a.lastFailureAt >= LOCK_WINDOW_MS) {
                a = new Attempt();
            }
            a.count++;
            a.lastFailureAt = now;
            return a;
        });
    }

    /** Clear all recorded failures for the email after a successful authentication. */
    public void recordSuccess(String email) {
        attempts.remove(normalize(email));
    }
}
