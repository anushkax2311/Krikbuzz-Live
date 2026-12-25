package com.krikbuzz.websocket;

import com.krikbuzz.common.Audience;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * /ws/events: chat and other non-ball messages. Best effort, with no replay: after reconnecting,
 * a client reloads history over REST and de-duplicates by id.
 */
@Component
class EventHub extends TextWebSocketHandler implements Audience {

    private static final int MAX_SESSIONS = 2000;

    private final Map<String, Set<WebSocketSession>> rooms = new ConcurrentHashMap<>();
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final BallHub ballHub;

    EventHub(BallHub ballHub) {
        this.ballHub = ballHub;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession raw) throws IOException {
        String matchId = UriComponentsBuilder.fromUri(raw.getUri()).build().getQueryParams().getFirst("matchId");
        if (matchId == null || matchId.length() > 40 || sessions.size() >= MAX_SESSIONS) {
            raw.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        var session = new ConcurrentWebSocketSessionDecorator(raw, 5_000, 256 * 1024);
        raw.getAttributes().put("matchId", matchId);
        sessions.put(raw.getId(), session);
        rooms.computeIfAbsent(matchId, k -> ConcurrentHashMap.newKeySet()).add(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession raw, CloseStatus status) {
        WebSocketSession session = sessions.remove(raw.getId());
        if (session != null) {
            rooms.get((String) raw.getAttributes().get("matchId")).remove(session);
        }
    }

    /** True if someone on this instance is on either channel. */
    @Override
    public boolean isWatched(String matchId) {
        return !rooms.getOrDefault(matchId, Set.of()).isEmpty() || ballHub.isWatched(matchId);
    }

    void deliver(String matchId, String json) {
        var message = new TextMessage(json);
        rooms.getOrDefault(matchId, Set.of()).forEach(session -> executor.execute(() -> {
            try {
                session.sendMessage(message);
            } catch (IOException | RuntimeException e) {
                try {
                    session.close(CloseStatus.SERVER_ERROR);
                } catch (IOException ignored) {
                    // Already closed.
                }
            }
        }));
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }
}
