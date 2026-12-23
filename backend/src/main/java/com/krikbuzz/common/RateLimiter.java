package com.krikbuzz.common;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RateLimiter.class);

    private final StringRedisTemplate redis;
    private final RedisScript<Long> script =
            RedisScript.of(new ClassPathResource("ratelimit/sliding-window.lua"), Long.class);
    private final LocalWindow fallback = new LocalWindow();

    RateLimiter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** Throws 429 with Retry-After once {@code limit} calls have been made within {@code window}. */
    public void require(String key, int limit, Duration window) {
        long now = System.currentTimeMillis();
        long waitMs;
        try {
            waitMs = redis.execute(script, List.of("krikbuzz:rate:" + key), Long.toString(now),
                    Long.toString(window.toMillis()), Integer.toString(limit), UUID.randomUUID().toString());
        } catch (RuntimeException e) {
            log.warn("Redis rate limit unavailable, limiting locally: {}", e.getMessage());
            waitMs = fallback.acquire(key, limit, window.toMillis(), now);
        }
        if (waitMs > 0) {
            var error = new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many requests, slow down");
            error.getHeaders().set(HttpHeaders.RETRY_AFTER, Long.toString((waitMs + 999) / 1000));
            throw error;
        }
    }
}
