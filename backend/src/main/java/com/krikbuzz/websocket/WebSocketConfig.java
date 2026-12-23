package com.krikbuzz.websocket;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
class WebSocketConfig implements WebSocketConfigurer {

    private final BallSocketHandler balls;
    private final EventHub events;
    private final String[] origins;

    WebSocketConfig(BallSocketHandler balls, EventHub events, @Value("${krikbuzz.allowed-origins}") String origins) {
        this.balls = balls;
        this.events = events;
        this.origins = Arrays.stream(origins.split(",")).map(String::trim).toArray(String[]::new);
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Browsers from other sites are refused; non-browser clients send no Origin and are accepted.
        registry.addHandler(balls, "/ws").setAllowedOrigins(origins);
        registry.addHandler(events, "/ws/events").setAllowedOrigins(origins);
    }
}
