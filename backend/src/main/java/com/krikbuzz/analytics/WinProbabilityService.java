package com.krikbuzz.analytics;

import com.krikbuzz.ball.BallFrame;
import com.krikbuzz.ball.BallService;
import com.krikbuzz.common.ApiException;
import com.krikbuzz.common.RateLimiter;
import com.krikbuzz.match.MatchService;
import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
class WinProbabilityService {

    private static final String MODEL = "Ball-by-ball dynamic programming over balls left, wickets lost and runs needed";
    private static final String DISCLAIMER = "Hypothetical scenario. The real match score is not changed.";

    private final BallService balls;
    private final MatchService matches;
    private final RateLimiter limiter;

    WinProbabilityService(BallService balls, MatchService matches, RateLimiter limiter) {
        this.balls = balls;
        this.matches = matches;
        this.limiter = limiter;
    }

    record Scenario(String type, Integer overs, Integer runs, Integer wickets) {
    }

    WinProbability current(String matchId) {
        var frame = latest(matchId);
        var d = frame.data();
        var s = new WinModel.Situation(d.innings(), d.score().runs(), d.score().wickets(), d.score().legalBalls(),
                d.score().target());
        var result = WinModel.evaluate(s);
        var match = matches.require(matchId);
        boolean battingHome = (d.innings() == 1) == (d.cycle() % 2 == 1);
        long batting = battingHome ? match.homeTeamId() : match.awayTeamId();
        long bowling = battingHome ? match.awayTeamId() : match.homeTeamId();

        int left = WinModel.BALLS - s.legalBalls();
        Double required = s.target() == null || left == 0 ? null : round(6.0 * Math.max(0, s.target() - s.runs()) / left);
        double pct = round(100 * result.battingWin());
        var inputs = new WinProbability.Inputs(s.runs(), s.wickets(), overs(s.legalBalls()), overs(left),
                round(s.legalBalls() == 0 ? 0 : 6.0 * s.runs() / s.legalBalls()), required, s.target());
        String explanation = s.target() == null
                ? "Estimate only. From %d for %d after %s overs, the model expects about %.0f runs, and gives the batting side a %.1f%% chance."
                        .formatted(s.runs(), s.wickets(), inputs.oversBowled(), result.projectedScore(), pct)
                : "Estimate only. The batting side needs %d from %d balls with %d wickets in hand, which the model rates at %.1f%%."
                        .formatted(Math.max(0, s.target() - s.runs()), left, 10 - s.wickets(), pct);
        return new WinProbability("Estimate", MODEL, d.innings(), batting, bowling, pct, round(100 - pct),
                result.projectedScore() == null ? null : round(result.projectedScore()), inputs, explanation);
    }

    WhatIfResult whatIf(long userId, String matchId, Scenario scenario) {
        limiter.require("whatif:" + userId, 20, Duration.ofMinutes(1));
        var d = latest(matchId).data();
        var actual = new WinModel.Situation(d.innings(), d.score().runs(), d.score().wickets(),
                d.score().legalBalls(), d.score().target());

        // Built as a new object. Nothing here can reach the stored match.
        WinModel.Situation changed;
        String description;
        switch (scenario.type()) {
            case "RUNS" -> {
                int overs = require(scenario.overs(), 1, 20, "overs");
                int runs = require(scenario.runs(), 0, 200, "runs");
                changed = new WinModel.Situation(actual.innings(), actual.runs() + runs, actual.wickets(),
                        Math.min(WinModel.BALLS, actual.legalBalls() + 6 * overs), actual.target());
                description = "What if the next %d over%s produce%s %d runs?".formatted(overs, overs == 1 ? "" : "s",
                        overs == 1 ? "s" : "", runs);
            }
            case "WICKETS" -> {
                int lost = require(scenario.wickets(), 1, 10, "wickets");
                changed = new WinModel.Situation(actual.innings(), actual.runs(),
                        Math.min(WinModel.WICKETS, actual.wickets() + lost), actual.legalBalls(), actual.target());
                description = "What if the batting team loses %d wicket%s right now?".formatted(lost, lost == 1 ? "" : "s");
            }
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "type must be RUNS or WICKETS");
        }
        return new WhatIfResult(true, DISCLAIMER, description, snapshot(actual), snapshot(changed));
    }

    private static WhatIfResult.Snapshot snapshot(WinModel.Situation s) {
        var r = WinModel.evaluate(s);
        return new WhatIfResult.Snapshot(s.runs(), s.wickets(), overs(s.legalBalls()), round(100 * r.battingWin()),
                r.projectedScore() == null ? null : round(r.projectedScore()));
    }

    private BallFrame latest(String matchId) {
        return balls.latest(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "The match has not started yet"));
    }

    private static int require(Integer value, int min, int max, String name) {
        if (value == null || value < min || value > max) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "%s must be between %d and %d".formatted(name, min, max));
        }
        return value;
    }

    private static String overs(int legalBalls) {
        return legalBalls / 6 + "." + legalBalls % 6;
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
