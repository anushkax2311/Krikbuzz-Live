package com.krikbuzz.scoreboard;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ScorecardController {

    private final ScorecardService scorecards;

    ScorecardController(ScorecardService scorecards) {
        this.scorecards = scorecards;
    }

    @GetMapping("/api/matches/{id}/scorecard")
    ScorecardView scorecard(@PathVariable String id) {
        return scorecards.current(id);
    }
}
