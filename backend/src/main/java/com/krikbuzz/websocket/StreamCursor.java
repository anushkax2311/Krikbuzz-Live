package com.krikbuzz.websocket;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.Executor;

/**
 * One connection's position in the ball stream. Replay and live delivery are the same loop:
 * "send everything after my cursor". There is no switch-over moment to get wrong.
 */
final class StreamCursor {

    interface Source {
        /** Frames with seq greater than {@code after}, ascending, without holes. */
        List<Frame> after(long after);
    }

    interface Sink {
        void send(String json) throws IOException;
    }

    private final Source source;
    private final Sink sink;
    private final Runnable onFailure;
    private final SerialTrigger trigger;
    private volatile long position;
    private volatile boolean closed;

    StreamCursor(long since, Source source, Sink sink, Runnable onFailure, Executor executor) {
        this.position = since;
        this.source = source;
        this.sink = sink;
        this.onFailure = onFailure;
        this.trigger = new SerialTrigger(executor, this::drain);
    }

    void signal() {
        trigger.fire();
    }

    void close() {
        closed = true;
    }

    long position() {
        return position;
    }

    private void drain() {
        try {
            for (var page = source.after(position); !page.isEmpty() && !closed; page = source.after(position)) {
                for (Frame frame : page) {
                    if (closed) {
                        return;
                    }
                    sink.send(frame.json());
                    position = frame.seq();
                }
            }
        } catch (IOException | RuntimeException e) {
            // The client reconnects with since=<last seq it received>, so nothing is lost.
            closed = true;
            onFailure.run();
        }
    }
}
