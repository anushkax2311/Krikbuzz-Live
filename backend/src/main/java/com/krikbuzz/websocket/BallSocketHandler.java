package com.krikbuzz.websocket;

import com.krikbuzz.common.ApiException;
import com.krikbuzz.match.MatchService;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

/** Public and read-only: anything a client sends is ignored. */
@Component
class BallSocketHandler extends TextWebSocketHandler {

    private static final int SEND_TIMEOUT_MS = 10_000;
    private static final int BUFFER_BYTES = 512 * 1024;

    private record Connection(WebSocketSession session, String matchId, String ip, StreamCursor cursor) {
    }

    private final BallHub hub;
    private final MatchService matches;
    private final int maxPerIp;
    private final Map<String, Connection> connections = new ConcurrentHashMap<>();
    private final Map<String, Integer> perIp = new ConcurrentHashMap<>();

    BallSocketHandler(BallHub hub, MatchService matches,
            @Value("${krikbuzz.websocket.max-per-ip}") int maxPerIp) {
        this.hub = hub;
        this.matches = matches;
        this.maxPerIp = maxPerIp;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession raw) throws IOException {
        var query = UriComponentsBuilder.fromUri(raw.getUri()).build().getQueryParams();
        String matchId = query.getFirst("matchId");
        long since = parseSince(query.getFirst("since"));
        if (matchId == null || since < 0 || !exists(matchId)) {
            raw.close(CloseStatus.POLICY_VIOLATION.withReason("Expected a valid matchId and since >= 0"));
            return;
        }
        InetSocketAddress remote = raw.getRemoteAddress();
        String ip = remote == null ? "unknown" : remote.getHostString();
        if (perIp.merge(ip, 1, Integer::sum) > maxPerIp) {
            release(ip);
            raw.close(CloseStatus.POLICY_VIOLATION.withReason("Too many connections"));
            return;
        }
        // The decorator makes sends from the ping thread and the replay thread safe together.
        var session = new ConcurrentWebSocketSessionDecorator(raw, SEND_TIMEOUT_MS, BUFFER_BYTES);
        var cursor = hub.register(matchId, since,
                json -> session.sendMessage(new TextMessage(json)), () -> closeQuietly(session));
        connections.put(raw.getId(), new Connection(session, matchId, ip, cursor));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Connection connection = connections.remove(session.getId());
        if (connection != null) {
            hub.unregister(connection.matchId(), connection.cursor());
            release(connection.ip());
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable error) {
        closeQuietly(session);
    }

    // Keeps proxies from dropping idle sockets and exposes dead ones.
    @Scheduled(fixedRate = 25_000)
    void ping() {
        connections.values().forEach(c -> {
            try {
                c.session().sendMessage(new PingMessage(ByteBuffer.allocate(0)));
            } catch (IOException | RuntimeException e) {
                closeQuietly(c.session());
            }
        });
    }

    private void release(String ip) {
        perIp.computeIfPresent(ip, (key, count) -> count > 1 ? count - 1 : null);
    }

    private boolean exists(String matchId) {
        try {
            matches.require(matchId);
            return true;
        } catch (ApiException e) {
            return false;
        }
    }

    private static long parseSince(String value) {
        try {
            return value == null ? 0 : Long.parseLong(value);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static void closeQuietly(WebSocketSession session) {
        try {
            session.close(CloseStatus.SERVER_ERROR);
        } catch (IOException ignored) {
            // Already gone; afterConnectionClosed cleans up.
        }
    }
}
