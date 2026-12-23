package com.krikbuzz.simulator;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SimulationController {

    private final MatchEngine engine;

    SimulationController(MatchEngine engine) {
        this.engine = engine;
    }

    record SimulateRequest(@Min(1) @Max(36) Integer balls) {
    }

    // Also enforced by URL rule in SecurityConfig.
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/matches/{id}/simulate")
    MatchEngine.SeqRange simulate(@PathVariable String id,
            @Valid @RequestBody(required = false) SimulateRequest body) {
        int count = body == null || body.balls() == null ? 1 : body.balls();
        return engine.simulate(id, count);
    }
}
