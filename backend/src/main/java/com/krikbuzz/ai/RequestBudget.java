package com.krikbuzz.ai;

import java.util.ArrayDeque;

/** At most N model calls a minute. Background work cannot use the share reserved for waiting users. */
final class RequestBudget {

    private final int perMinute;
    private final int reserved;
    private final ArrayDeque<Long> calls = new ArrayDeque<>();

    RequestBudget(int perMinute, int reserved) {
        this.perMinute = perMinute;
        this.reserved = reserved;
    }

    synchronized boolean tryAcquire(boolean background, long nowMs) {
        while (!calls.isEmpty() && nowMs - calls.peekFirst() >= 60_000) {
            calls.pollFirst();
        }
        if (calls.size() >= (background ? perMinute - reserved : perMinute)) {
            return false;
        }
        calls.addLast(nowMs);
        return true;
    }
}
