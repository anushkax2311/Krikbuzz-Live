package com.krikbuzz.notification;

import com.krikbuzz.common.ApiException;
import com.krikbuzz.common.RateLimiter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/push")
class PushController {

    private final PushService push;
    private final RateLimiter limiter;

    PushController(PushService push, RateLimiter limiter) {
        this.push = push;
        this.limiter = limiter;
    }

    record Subscription(@NotBlank @Size(max = 600) String endpoint) {
    }

    @GetMapping("/public-key")
    Map<String, String> publicKey() {
        return Map.of("key", push.keys().publicKey());
    }

    @PostMapping("/subscriptions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void subscribe(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Subscription body) {
        long userId = Long.parseLong(jwt.getSubject());
        limiter.require("push:" + userId, 10, Duration.ofMinutes(1));
        if (!Vapid.allowedEndpoint(body.endpoint())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported push service");
        }
        push.subscribe(userId, body.endpoint());
    }

    @DeleteMapping("/subscriptions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unsubscribe(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Subscription body) {
        push.unsubscribe(Long.parseLong(jwt.getSubject()), body.endpoint());
    }
}
