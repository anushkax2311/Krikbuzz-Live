package com.krikbuzz.websocket;

import com.krikbuzz.ball.BallFrame;
import com.krikbuzz.ball.BallService;
import com.krikbuzz.match.MatchService;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/** All ball connections of this instance, grouped by match. */
@Component
class BallHub {

    private static final int PAGE = 500;
    private static final int CACHE = 2000;

    private final BallService balls;
    private final MatchService matches;
    private final ObjectMapper json;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final Map<String, Channel> channels = new ConcurrentHashMap<>();

    BallHub(BallService balls, MatchService matches, ObjectMapper json) {
        this.balls = balls;
        this.matches = matches;
        this.json = json;
    }

    private final class Channel {
        final Set<StreamCursor> cursors = ConcurrentHashMap.newKeySet();
        final RecentFrames recent;
        final SerialTrigger refresh;

        Channel(String matchId) {
            recent = new RecentFrames(CACHE, matches.require(matchId).lastSeq());
            refresh = new SerialTrigger(executor, () -> load(matchId));
        }

        private void load(String matchId) {
            List<Frame> page;
            do {
                page = fromDatabase(matchId, recent.head());
                page.forEach(recent::add);
            } while (page.size() == PAGE);
            cursors.forEach(StreamCursor::signal);
        }

        List<Frame> after(String matchId, long seq) {
            List<Frame> cached = recent.after(seq, PAGE);
            return cached != null ? cached : fromDatabase(matchId, seq);
        }
    }

    StreamCursor register(String matchId, long since, StreamCursor.Sink sink, Runnable onFailure) {
        Channel channel = channels.computeIfAbsent(matchId, Channel::new);
        var cursor = new StreamCursor(since, seq -> channel.after(matchId, seq), sink, onFailure, executor);
        channel.cursors.add(cursor);
        cursor.signal();           // starts the replay
        channel.refresh.fire();    // and picks up anything the cache has not seen
        return cursor;
    }

    void unregister(String matchId, StreamCursor cursor) {
        cursor.close();
        Channel channel = channels.get(matchId);
        if (channel != null) {
            channel.cursors.remove(cursor);
        }
    }

    boolean isWatched(String matchId) {
        Channel channel = channels.get(matchId);
        return channel != null && !channel.cursors.isEmpty();
    }

    /** "There is something new." Safe to call any number of times, from any thread. */
    void wake(String matchId) {
        Channel channel = channels.get(matchId);
        if (channel != null && !channel.cursors.isEmpty()) {
            channel.refresh.fire();
        }
    }

    /** Catches anything a lost Redis message would have announced. One cheap query per watched match. */
    @Scheduled(fixedDelay = 1000)
    void safetyPoll() {
        channels.forEach((matchId, channel) -> {
            if (!channel.cursors.isEmpty() && matches.require(matchId).lastSeq() > channel.recent.head()) {
                channel.refresh.fire();
            }
        });
    }

    private List<Frame> fromDatabase(String matchId, long after) {
        return balls.page(matchId, after, PAGE).stream().map(this::serialise).toList();
    }

    private Frame serialise(BallFrame ball) {
        return new Frame(ball.seq(), json.writeValueAsString(ball));
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }
}
