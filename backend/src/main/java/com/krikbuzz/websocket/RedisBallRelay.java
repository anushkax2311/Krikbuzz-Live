package com.krikbuzz.websocket;

import com.krikbuzz.ball.BallRecorded;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.transaction.event.TransactionalEventListener;

/** Tells every instance, this one included, that a match has a new committed ball. */
@Configuration
class RedisBallRelay {

    private static final Logger log = LoggerFactory.getLogger(RedisBallRelay.class);
    private static final String CHANNEL = "krikbuzz:balls";

    private final BallHub hub;
    private final StringRedisTemplate redis;

    RedisBallRelay(BallHub hub, StringRedisTemplate redis) {
        this.hub = hub;
        this.redis = redis;
    }

    // Default phase is AFTER_COMMIT: a ball is always stored before anyone hears of it.
    @TransactionalEventListener
    void onBall(BallRecorded event) {
        hub.wake(event.matchId());   // local clients do not depend on Redis
        try {
            redis.convertAndSend(CHANNEL, event.matchId());
        } catch (RuntimeException e) {
            // Other instances catch up through the 1 s safety poll.
            log.warn("Redis publish failed: {}", e.getMessage());
        }
    }

    @Bean
    RedisMessageListenerContainer ballListener(RedisConnectionFactory factory) {
        var container = new RedisMessageListenerContainer();
        container.setConnectionFactory(factory);
        container.addMessageListener(
                (message, pattern) -> hub.wake(new String(message.getBody(), StandardCharsets.UTF_8)),
                new ChannelTopic(CHANNEL));
        return container;
    }
}
