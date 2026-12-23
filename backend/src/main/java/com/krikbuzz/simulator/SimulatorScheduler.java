package com.krikbuzz.simulator;

import com.krikbuzz.innings.InningsService;
import com.krikbuzz.match.MatchService;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@ConditionalOnProperty(name = "krikbuzz.simulator.enabled", havingValue = "true")
class SimulatorScheduler {

    private static final Logger log = LoggerFactory.getLogger(SimulatorScheduler.class);

    private final MatchService matches;
    private final MatchEngine engine;
    private final InningsService innings;
    private final Duration retention;

    SimulatorScheduler(MatchService matches, MatchEngine engine, InningsService innings,
            @Value("${krikbuzz.simulator.retention-hours}") long retentionHours) {
        this.matches = matches;
        this.engine = engine;
        this.innings = innings;
        this.retention = Duration.ofHours(retentionHours);
    }

    // Polls often; the database decides whether a ball is actually due.
    @Scheduled(fixedDelay = 500)
    void tick() {
        for (String id : matches.ids()) {
            try {
                engine.tick(id);
            } catch (RuntimeException e) {
                // The transaction rolled back, so the next tick simply retries the same ball.
                log.error("Simulator tick failed for match {}", id, e);
            }
        }
    }

    @Scheduled(fixedDelay = 3_600_000, initialDelay = 60_000)
    void prune() {
        int removed = innings.pruneCompletedBefore(Instant.now().minus(retention));
        if (removed > 0) {
            log.info("Pruned {} old innings", removed);
        }
    }
}
