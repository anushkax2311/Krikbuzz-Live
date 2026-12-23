package com.krikbuzz.fanpulse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class FanPulseController {

    private final FanPulseService service;

    FanPulseController(FanPulseService service) {
        this.service = service;
    }

    record ReactionRequest(@NotNull ReactionType type) {
    }

    @PostMapping("/api/matches/{id}/reactions")
    @ResponseStatus(HttpStatus.CREATED)
    void react(@AuthenticationPrincipal Jwt jwt, @PathVariable String id, @Valid @RequestBody ReactionRequest body) {
        service.react(Long.parseLong(jwt.getSubject()), id, body.type());
    }

    @GetMapping("/api/matches/{id}/pulse")
    PulseCalculator.Pulse pulse(@PathVariable String id) {
        return service.pulse(id);
    }
}
