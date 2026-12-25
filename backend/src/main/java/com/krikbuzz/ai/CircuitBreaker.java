package com.krikbuzz.ai;

/** After several failures in a row, stops calling for a while so users get the fallback at once. */
final class CircuitBreaker {

    private final int threshold;
    private final long cooldownMs;
    private int failures;
    private long openUntil;

    CircuitBreaker(int threshold, long cooldownMs) {
        this.threshold = threshold;
        this.cooldownMs = cooldownMs;
    }

    synchronized boolean allows(long nowMs) {
        return nowMs >= openUntil;
    }

    synchronized void success() {
        failures = 0;
        openUntil = 0;
    }

    synchronized void failure(long nowMs) {
        if (++failures >= threshold) {
            openUntil = nowMs + cooldownMs;
        }
    }
}
