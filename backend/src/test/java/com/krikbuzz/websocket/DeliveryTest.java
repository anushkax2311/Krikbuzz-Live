package com.krikbuzz.websocket;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class DeliveryTest {

    @Test
    void cacheRefusesToServeAcrossAHole() {
        var recent = new RecentFrames(3, 0);
        LongStream.rangeClosed(1, 5).forEach(i -> recent.add(new Frame(i, "")));
        assertThat(recent.after(1, 10)).isNull();                 // evicted: go to the database
        assertThat(recent.after(2, 10)).extracting(Frame::seq).containsExactly(3L, 4L, 5L);
        assertThat(recent.after(5, 10)).isEmpty();
    }

    @Test
    void cursorDeliversEverythingOnceWhileBallsAreStillBeingWritten() throws Exception {
        var stored = new CopyOnWriteArrayList<Frame>();
        var received = new CopyOnWriteArrayList<String>();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            LongStream.rangeClosed(1, 500).forEach(i -> stored.add(new Frame(i, Long.toString(i))));
            // A snapshot, like a database page. CopyOnWriteArrayList.subList is a live view that throws
            // ConcurrentModificationException while the writer keeps adding, which the cursor treats as a dead client.
            StreamCursor.Source source = after -> {
                Frame[] snapshot = stored.toArray(new Frame[0]);
                return List.of(snapshot).subList((int) after, (int) Math.min(snapshot.length, after + 50));
            };
            var cursor = new StreamCursor(0, source, received::add, () -> { }, executor);
            cursor.signal();
            for (long i = 501; i <= 5000; i++) {
                stored.add(new Frame(i, Long.toString(i)));
                cursor.signal();
            }
            long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
            while (received.size() < 5000 && System.nanoTime() < deadline) {
                Thread.sleep(5);
            }
        }
        List<String> expected = LongStream.rangeClosed(1, 5000).mapToObj(Long::toString).toList();
        assertThat(received).containsExactlyElementsOf(expected);
    }
}
