package com.krikbuzz.websocket;

import com.krikbuzz.common.LiveEvent;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.context.event.EventListener;
import tools.jackson.databind.ObjectMapper;

/** Sends live events through Redis so every instance can reach its own clients. */
@Configuration
class RedisEventRelay {

    private static final Logger log = LoggerFactory.getLogger(RedisEventRelay.class);
    private static final String CHANNEL = "krikbuzz:events";

    private final EventHub hub;
    private final StringRedisTemplate redis;
    private final ObjectMapper json;

    RedisEventRelay(EventHub hub, StringRedisTemplate redis, ObjectMapper json) {
        this.hub = hub;
        this.redis = redis;
        this.json = json;
    }

    @EventListener
    void onEvent(LiveEvent event) {
        String payload = json.writeValueAsString(Map.of("type", event.type(), "data", event.data()));
        try {
            // Match ids contain no newline, so it safely separates the id from the JSON.
            redis.convertAndSend(CHANNEL, event.matchId() + "\n" + payload);
        } catch (RuntimeException e) {
            log.warn("Redis publish failed, delivering locally only: {}", e.getMessage());
            hub.deliver(event.matchId(), payload);
        }
    }

    @Bean
    RedisMessageListenerContainer eventListener(RedisConnectionFactory factory) {
        var container = new RedisMessageListenerContainer();
        container.setConnectionFactory(factory);
        container.addMessageListener((message, pattern) -> {
            String[] parts = new String(message.getBody(), StandardCharsets.UTF_8).split("\n", 2);
            hub.deliver(parts[0], parts[1]);
        }, new ChannelTopic(CHANNEL));
        return container;
    }
}
