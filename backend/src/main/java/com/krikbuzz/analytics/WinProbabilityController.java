package com.krikbuzz.analytics;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class WinProbabilityController {

    private final WinProbabilityService service;

    WinProbabilityController(WinProbabilityService service) {
        this.service = service;
    }

    record WhatIfRequest(@NotNull @Pattern(regexp = "RUNS|WICKETS") String type, Integer overs, Integer runs,
            Integer wickets) {
    }

    @GetMapping("/api/matches/{id}/win-probability")
    WinProbability winProbability(@PathVariable String id) {
        return service.current(id);
    }

    @PostMapping("/api/matches/{id}/what-if")
    WhatIfResult whatIf(@AuthenticationPrincipal Jwt jwt, @PathVariable String id, @Valid @RequestBody WhatIfRequest body) {
        return service.whatIf(Long.parseLong(jwt.getSubject()), id,
                new WinProbabilityService.Scenario(body.type(), body.overs(), body.runs(), body.wickets()));
    }
}
