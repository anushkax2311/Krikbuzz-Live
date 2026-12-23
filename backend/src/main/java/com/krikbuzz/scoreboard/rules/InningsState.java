package com.krikbuzz.scoreboard.rules;

import java.util.List;
import java.util.Map;

/**
 * Everything needed to apply the next delivery. Immutable, and independent of Spring and the database.
 *
 * @param battingOrder  player ids of the batting side, in order
 * @param bowlers       player ids of the fielding side who can bowl
 * @param bowlerBalls   legal balls bowled so far, per bowler
 * @param bowlerId      bowler of the next delivery
 * @param overConceded  runs charged to the bowler in the current over, for maidens
 * @param target        runs needed to win, or null in the first innings
 */
public record InningsState(
        List<Long> battingOrder, List<Long> bowlers, Map<Long, Integer> bowlerBalls,
        int runs, int wickets, int legalBalls,
        long strikerId, long nonStrikerId, long bowlerId,
        boolean freeHit, int overConceded, Integer target) {

    public static final int BALLS_PER_OVER = 6;
    public static final int MAX_BALLS = 120;
    public static final int MAX_BALLS_PER_BOWLER = 24;
    public static final int ALL_OUT = 10;

    public InningsState {
        battingOrder = List.copyOf(battingOrder);
        bowlers = List.copyOf(bowlers);
        bowlerBalls = Map.copyOf(bowlerBalls);
    }

    public static InningsState start(List<Long> battingOrder, List<Long> bowlers, Integer target) {
        return new InningsState(battingOrder, bowlers, Map.of(), 0, 0, 0,
                battingOrder.get(0), battingOrder.get(1), bowlers.get(0), false, 0, target);
    }

    public boolean complete() {
        return wickets >= ALL_OUT || legalBalls >= MAX_BALLS || (target != null && runs >= target);
    }

    /** 1-based number of the over the next delivery belongs to. */
    public int currentOver() {
        return legalBalls / BALLS_PER_OVER + 1;
    }
}
