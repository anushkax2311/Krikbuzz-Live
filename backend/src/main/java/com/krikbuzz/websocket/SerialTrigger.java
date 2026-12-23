package com.krikbuzz.websocket;

import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Runs a task on demand, never twice at once, and never loses a request.
 * A fire() that arrives while the task is running makes it run once more afterwards.
 */
final class SerialTrigger {

    private final AtomicInteger pending = new AtomicInteger();
    private final Executor executor;
    private final Runnable task;

    SerialTrigger(Executor executor, Runnable task) {
        this.executor = executor;
        this.task = task;
    }

    void fire() {
        // Only the caller that moves the count from 0 starts a runner.
        if (pending.getAndIncrement() == 0) {
            executor.execute(this::run);
        }
    }

    private void run() {
        int seen = 1;
        do {
            try {
                task.run();
            } catch (RuntimeException e) {
                pending.set(0);   // allow the next fire() to retry
                throw e;
            }
            seen = pending.addAndGet(-seen);
        } while (seen != 0);
    }
}
