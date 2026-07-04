package com.moneymind.apiserver.ratelimit;

import com.moneymind.apiserver.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-user rate limiter for the LLM-backed endpoints (ask, chat, assistant, advisor).
 *
 * <p>Each of those calls can fan out to the paid Anthropic API, so an authenticated user
 * could otherwise run up an unbounded bill or starve the service. A fixed-window counter
 * keyed by user id caps usage at {@link #MAX_REQUESTS} per {@link #WINDOW_MS}; exceeding it
 * yields HTTP 429 via {@link BusinessException}.
 *
 * <p>This is process-local state — sufficient for a single instance. A multi-instance
 * deployment should back it with Redis (mirrors {@code LoginAttemptService}).
 */
@Service
public class AiRateLimitService {

    static final int MAX_REQUESTS = 20;
    static final long WINDOW_MS = 60 * 1000L; // 20 AI requests per minute per user

    private final Map<Long, Window> windows = new ConcurrentHashMap<>();

    private static final class Window {
        long windowStart;
        int count;
    }

    /**
     * Records one AI request for the user and throws {@link BusinessException} with status
     * 429 if they have exceeded the allowance for the current window.
     */
    public void check(Long userId) {
        long now = System.currentTimeMillis();
        int[] count = new int[1];
        windows.compute(userId, (k, w) -> {
            if (w == null || now - w.windowStart >= WINDOW_MS) {
                w = new Window();
                w.windowStart = now;
            }
            w.count++;
            count[0] = w.count;
            return w;
        });
        if (count[0] > MAX_REQUESTS) {
            throw new BusinessException(
                    "You're sending AI requests too quickly. Please wait a minute and try again.",
                    HttpStatus.TOO_MANY_REQUESTS);
        }
    }
}
