package com.krikbuzz.websocket;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** A small cache of the newest balls of one match. The database stays the source of truth. */
final class RecentFrames {

    private final int capacity;
    private final TreeMap<Long, Frame> frames = new TreeMap<>();
    private long head;

    RecentFrames(int capacity, long head) {
        this.capacity = capacity;
        this.head = head;
    }

    /** Highest seq seen. */
    synchronized long head() {
        return head;
    }

    /** Only accepts the direct successor of head, so the cache can never contain a hole. */
    synchronized void add(Frame frame) {
        if (frame.seq() <= head) {
            return;
        }
        if (frame.seq() != head + 1) {
            frames.clear();
        }
        frames.put(frame.seq(), frame);
        head = frame.seq();
        while (frames.size() > capacity) {
            frames.pollFirstEntry();
        }
    }

    /** Null means "not cached, ask the database". An empty list means "nothing newer is known". */
    synchronized List<Frame> after(long seq, int limit) {
        if (seq >= head) {
            return List.of();
        }
        if (!frames.containsKey(seq + 1)) {
            return null;
        }
        List<Frame> page = new ArrayList<>();
        for (Frame frame : frames.tailMap(seq, false).values()) {
            if (page.size() == limit) {
                break;
            }
            page.add(frame);
        }
        return page;
    }
}
