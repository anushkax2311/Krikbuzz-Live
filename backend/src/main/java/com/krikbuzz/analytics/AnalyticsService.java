package com.krikbuzz.analytics;

import com.krikbuzz.ball.BallService;
import com.krikbuzz.match.MatchService;
import org.springframework.stereotype.Service;

@Service
class AnalyticsService {

    private final MatchService matches;
    private final BallService balls;

    AnalyticsService(MatchService matches, BallService balls) {
        this.matches = matches;
        this.balls = balls;
    }

    /** Defaults to the innings in progress, or the previous one if the new one has no ball yet. */
    AnalyticsCalculator.Analytics forInnings(String matchId, Integer requested) {
        var match = matches.require(matchId);
        int innings = requested != null ? requested : match.currentInnings();
        var list = balls.ofInnings(matchId, match.cycle(), innings);
        if (list.isEmpty() && requested == null && innings == 2) {
            innings = 1;
            list = balls.ofInnings(matchId, match.cycle(), 1);
        }
        return AnalyticsCalculator.compute(innings, list);
    }
}
