package com.scholarmate.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts requests per key (for example "login:" + client IP) in fixed time windows.
 *
 * <p>State is kept in memory, which is enough for a single API instance. Running several
 * instances would need a shared store such as the database or Redis.
 */
@Component
public class RequestRateLimiter {

    private static final int MAX_TRACKED_KEYS = 10_000;

    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public RequestRateLimiter(Clock clock) {
        this.clock = clock;
    }

    /**
     * Records one request for {@code key}.
     *
     * @return 0 if the request is allowed, otherwise the number of seconds until it will be
     */
    public long tryAcquire(String key, int limit, Duration window) {
        Instant now = clock.instant();
        if (windows.size() > MAX_TRACKED_KEYS) {
            windows.values().removeIf(w -> !w.resetsAt.isAfter(now));
        }
        Window current = windows.compute(key, (k, existing) ->
                existing == null || !existing.resetsAt.isAfter(now)
                        ? new Window(now.plus(window), 1)
                        : new Window(existing.resetsAt, existing.count + 1));
        if (current.count <= limit) {
            return 0;
        }
        return Math.max(1, Duration.between(now, current.resetsAt).toSeconds());
    }

    private record Window(Instant resetsAt, int count) {
    }
}
