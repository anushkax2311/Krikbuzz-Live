package com.krikbuzz.simulator;

import com.krikbuzz.ball.BallService;
import com.krikbuzz.ball.NewBall;
import com.krikbuzz.common.InningsCompleted;
import org.springframework.context.ApplicationEventPublisher;
import com.krikbuzz.innings.InningsService;
import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchService;
import com.krikbuzz.prediction.PredictionService;
import com.krikbuzz.scoreboard.rules.CricketRules;
import java.time.Duration;
import java.time.Instant;
import java.util.SplittableRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Bowls deliveries. Each public method is one transaction holding the match row lock. */
@Service
public class MatchEngine {

    private final MatchService matches;
    private final InningsService innings;
    private final BallService balls;
    private final PredictionService predictions;
    private final ApplicationEventPublisher events;
    private final Duration interval;

    MatchEngine(MatchService matches, InningsService innings, BallService balls, PredictionService predictions,
            ApplicationEventPublisher events,
            @Value("${krikbuzz.simulator.interval-ms}") long intervalMs) {
        this.matches = matches;
        this.innings = innings;
        this.balls = balls;
        this.predictions = predictions;
        this.events = events;
        this.interval = Duration.ofMillis(intervalMs);
    }

    public record SeqRange(long fromSeq, long toSeq) {
    }

    /** Bowls one ball if it is due and no one else is bowling it. */
    @Transactional
    public void tick(String matchId) {
        Instant now = Instant.now();
        matches.claimDue(matchId, now).ifPresent(match -> {
            bowl(match);
            match.scheduleNextBall(now.plus(interval));
        });
    }

    @Transactional
    public SeqRange simulate(String matchId, int count) {
        Match match = matches.lock(matchId);
        long from = match.lastSeq() + 1;
        for (int i = 0; i < count; i++) {
            bowl(match);
        }
        return new SeqRange(from, match.lastSeq());
    }

    private void bowl(Match match) {
        var current = innings.currentOrStart(match);
        var before = innings.state(current);
        long seq = match.takeNextSeq();
        // Seeded from stored values, so the same database state always produces the same ball.
        var random = new SplittableRandom(match.simSeed() ^ (seq * 0x9E3779B97F4A7C15L));
        var delivery = DeliveryGenerator.next(random, before.freeHit());
        var outcome = CricketRules.apply(before, delivery);

        innings.record(current, before, delivery, outcome);
        balls.save(new NewBall(match.id(), current.id(), match.cycle(), match.currentInnings(), seq,
                before, delivery, outcome.after(), outcome.dismissedId()));

        boolean inningsOver = outcome.after().complete();
        if (outcome.overEnded() || inningsOver) {
            // An innings can end mid-over; that over is scored on the runs actually made.
            predictions.settleOver(match.id(), match.cycle(), match.currentInnings(), before.currentOver());
        }
        if (inningsOver) {
            predictions.voidOpen(match.id(), match.cycle(), match.currentInnings());
            events.publishEvent(new InningsCompleted(match.id(), match.cycle(), match.currentInnings()));
            match.advanceInnings();
        }
    }
}
