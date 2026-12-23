package com.krikbuzz.common;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Per-instance sliding window, used only while Redis is unreachable. */
final class LocalWindow {

    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    /** Returns 0 if allowed, otherwise milliseconds to wait. */
    long acquire(String key, int limit, long windowMs, long now) {
        long[] wait = {0};
        hits.compute(key, (k, queue) -> {
            Deque<Long> q = queue == null ? new ArrayDeque<>() : queue;
            while (!q.isEmpty() && q.peekFirst() <= now - windowMs) {
                q.pollFirst();
            }
            if (q.size() < limit) {
                q.addLast(now);
            } else {
                wait[0] = q.peekFirst() + windowMs - now;
            }
            return q;
        });
        return wait[0];
    }
}
