package com.krikbuzz.leaderboard;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class LeaderboardController {

    private final LeaderboardService leaderboard;

    LeaderboardController(LeaderboardService leaderboard) {
        this.leaderboard = leaderboard;
    }

    @GetMapping("/api/matches/{id}/leaderboard")
    List<LeaderboardService.Entry> leaderboard(@PathVariable String id) {
        return leaderboard.top(id);
    }
}
