package com.krikbuzz.scoreboard.rules;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

public final class CricketRules {

    private CricketRules() {
    }

    /**
     * @param after       state for the next delivery
     * @param dismissedId batter who is out, or null
     * @param overEnded   true if this delivery completed an over
     * @param maiden      true if that completed over cost the bowler nothing
     */
    public record Outcome(InningsState after, Long dismissedId, boolean overEnded, boolean maiden) {
    }

    public static Outcome apply(InningsState s, Delivery d) {
        if (s.complete()) {
            throw new IllegalStateException("The innings is over");
        }
        if (s.freeHit() && d.wicket() != null && d.wicket() != Wicket.RUN_OUT) {
            throw new IllegalArgumentException("Only run out is possible on a free hit");
        }

        int runs = s.runs() + d.total();
        int legalBalls = s.legalBalls() + (d.legal() ? 1 : 0);
        int wickets = s.wickets() + (d.wicket() != null ? 1 : 0);
        int overConceded = s.overConceded() + d.chargedToBowler();
        Map<Long, Integer> bowlerBalls = new HashMap<>(s.bowlerBalls());
        bowlerBalls.merge(s.bowlerId(), d.legal() ? 1 : 0, Integer::sum);

        long striker = s.strikerId();
        long nonStriker = s.nonStrikerId();
        Long dismissed = null;
        if (d.wicket() != null) {
            // Simplification: the batter on strike is the one dismissed, and the new batter takes that end.
            dismissed = striker;
            if (wickets < InningsState.ALL_OUT) {
                striker = s.battingOrder().get(wickets + 1);
            }
        }
        if (d.runsCrossed() % 2 == 1) {
            long swap = striker;
            striker = nonStriker;
            nonStriker = swap;
        }

        boolean overEnded = d.legal() && legalBalls % InningsState.BALLS_PER_OVER == 0;
        boolean maiden = overEnded && overConceded == 0;
        long bowler = s.bowlerId();
        if (overEnded) {
            long swap = striker;
            striker = nonStriker;
            nonStriker = swap;
            overConceded = 0;
            if (legalBalls < InningsState.MAX_BALLS) {
                bowler = nextBowler(s, bowlerBalls);
            }
        }

        // A no-ball earns a free hit, and a wide does not use it up.
        boolean freeHit = d.noBallRuns() > 0 || (s.freeHit() && !d.legal());

        var after = new InningsState(s.battingOrder(), s.bowlers(), bowlerBalls, runs, wickets, legalBalls,
                striker, nonStriker, bowler, freeHit, overConceded, s.target());
        return new Outcome(after, dismissed, overEnded, maiden);
    }

    /** Not the previous bowler, under the four-over cap, and with the fewest balls bowled so far. */
    private static long nextBowler(InningsState s, Map<Long, Integer> bowled) {
        return s.bowlers().stream()
                .filter(id -> id != s.bowlerId())
                .filter(id -> bowled.getOrDefault(id, 0) < InningsState.MAX_BALLS_PER_BOWLER)
                .min(Comparator.comparingInt((Long id) -> bowled.getOrDefault(id, 0)))
                .orElseThrow(() -> new IllegalStateException("No eligible bowler"));
    }
}
