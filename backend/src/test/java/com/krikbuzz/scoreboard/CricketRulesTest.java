package com.krikbuzz.scoreboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.krikbuzz.scoreboard.rules.CricketRules;
import com.krikbuzz.scoreboard.rules.Delivery;
import com.krikbuzz.scoreboard.rules.InningsState;
import com.krikbuzz.scoreboard.rules.Wicket;
import com.krikbuzz.simulator.DeliveryGenerator;
import java.util.List;
import java.util.Random;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class CricketRulesTest {

    private final InningsState start = InningsState.start(ids(1, 11), ids(21, 26), null);

    @Test
    void wideAddsARunButNoBall() {
        var after = apply(start, new Delivery(0, 1, 0, 0, 0, null));
        assertThat(after.runs()).isEqualTo(1);
        assertThat(after.legalBalls()).isZero();
        assertThat(after.strikerId()).isEqualTo(1);
    }

    @Test
    void oddRunsRotateStrikeAndLegByesDoNotChargeTheBowler() {
        var after = apply(start, new Delivery(0, 0, 0, 0, 1, null));
        assertThat(after.strikerId()).isEqualTo(2);
        assertThat(after.overConceded()).isZero();
    }

    @Test
    void sixDotBallsAreAMaidenThatSwapsEndsAndChangesBowler() {
        var state = start;
        CricketRules.Outcome last = null;
        for (int i = 0; i < 6; i++) {
            last = CricketRules.apply(state, dot());
            state = last.after();
        }
        assertThat(last.maiden()).isTrue();
        assertThat(state.strikerId()).isEqualTo(2);
        assertThat(state.bowlerId()).isNotEqualTo(21);
    }

    @Test
    void noBallGivesAFreeHitThatSurvivesAWide() {
        var after = apply(apply(start, new Delivery(0, 0, 1, 0, 0, null)), new Delivery(0, 1, 0, 0, 0, null));
        assertThat(after.freeHit()).isTrue();
        assertThatThrownBy(() -> CricketRules.apply(after, new Delivery(0, 0, 0, 0, 0, Wicket.BOWLED)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void wicketBringsInTheNextBatter() {
        var after = apply(start, new Delivery(0, 0, 0, 0, 0, Wicket.CAUGHT));
        assertThat(after.wickets()).isEqualTo(1);
        assertThat(after.strikerId()).isEqualTo(3);
    }

    @Test
    void thousandsOfSimulatedInningsNeverBreakTheRules() {
        var random = new Random(42);
        for (int i = 0; i < 2000; i++) {
            var state = InningsState.start(ids(1, 11), ids(21, 26), i % 2 == 0 ? null : 160);
            while (!state.complete()) {
                state = apply(state, DeliveryGenerator.next(random, state.freeHit()));
                assertThat(state.strikerId()).isNotEqualTo(state.nonStrikerId());
            }
            assertThat(state.wickets()).isLessThanOrEqualTo(10);
            assertThat(state.legalBalls()).isLessThanOrEqualTo(120);
            assertThat(state.bowlerBalls().values()).allMatch(balls -> balls <= 24);
            assertThat(state.bowlerBalls().values().stream().mapToInt(Integer::intValue).sum())
                    .isEqualTo(state.legalBalls());
        }
    }

    private static InningsState apply(InningsState state, Delivery delivery) {
        return CricketRules.apply(state, delivery).after();
    }

    private static Delivery dot() {
        return new Delivery(0, 0, 0, 0, 0, null);
    }

    private static List<Long> ids(long from, long to) {
        return LongStream.rangeClosed(from, to).boxed().toList();
    }
}
