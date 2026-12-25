package com.krikbuzz.notification;

import com.krikbuzz.ball.BallRecorded;
import com.krikbuzz.ball.BallService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

/** Tells subscribed browsers about wickets. The message has no body; the service worker fetches the ball. */
@Service
class PushService {

    private static final Logger log = LoggerFactory.getLogger(PushService.class);
    /** The demo takes a wicket every minute or so; one alert a minute is enough. */
    private static final long QUIET_MS = 60_000;

    private final JdbcTemplate db;
    private final BallService balls;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Map<String, Long> lastSent = new ConcurrentHashMap<>();
    private Vapid.Keys keys;

    PushService(JdbcTemplate db, BallService balls) {
        this.db = db;
        this.balls = balls;
    }

    synchronized Vapid.Keys keys() {
        if (keys == null) {
            try {
                var fresh = Vapid.generate();
                // Another instance may have got there first; whatever is stored wins.
                db.update("insert into vapid_keys (id, public_key, private_key) values (1, ?, ?) on conflict do nothing",
                        fresh.publicKey(), fresh.privateKey());
                keys = db.queryForObject("select public_key, private_key from vapid_keys where id = 1",
                        (row, n) -> new Vapid.Keys(row.getString(1), row.getString(2)));
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException("Cannot create push keys", e);
            }
        }
        return keys;
    }

    void subscribe(long userId, String endpoint) {
        db.update("insert into push_subscriptions (user_id, endpoint) values (?, ?) "
                + "on conflict (endpoint) do update set user_id = excluded.user_id", userId, endpoint);
    }

    void unsubscribe(long userId, String endpoint) {
        db.update("delete from push_subscriptions where user_id = ? and endpoint = ?", userId, endpoint);
    }

    // After the commit and on its own thread: a slow push service never delays a ball.
    @TransactionalEventListener
    void onBall(BallRecorded event) {
        Thread.startVirtualThread(() -> {
            try {
                notifyIfWicket(event);
            } catch (RuntimeException e) {
                log.warn("Push failed: {}", e.getClass().getSimpleName());
            }
        });
    }

    private void notifyIfWicket(BallRecorded event) {
        var page = balls.page(event.matchId(), event.seq() - 1, 1);
        if (page.isEmpty() || page.getFirst().data().wicket() == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastSent.getOrDefault(event.matchId(), 0L) < QUIET_MS) {
            return;
        }
        lastSent.put(event.matchId(), now);
        db.queryForList("select endpoint from push_subscriptions order by id desc limit 500", String.class)
                .forEach(endpoint -> Thread.startVirtualThread(() -> send(endpoint)));
    }

    private void send(String endpoint) {
        try {
            var uri = URI.create(endpoint);
            var request = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", Vapid.authorization(keys(), uri, System.currentTimeMillis() / 1000 + 3600))
                    .header("TTL", "60")
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();
            int status = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status == 404 || status == 410) {
                db.update("delete from push_subscriptions where endpoint = ?", endpoint);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.debug("Push not delivered: {}", e.getClass().getSimpleName());
        }
    }
}
