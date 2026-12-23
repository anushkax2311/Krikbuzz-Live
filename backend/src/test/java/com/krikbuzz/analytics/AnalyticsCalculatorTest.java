package com.krikbuzz.analytics;

import static org.assertj.core.api.Assertions.assertThat;

import com.krikbuzz.ball.BallFrame;
import com.krikbuzz.scoreboard.rules.Wicket;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnalyticsCalculatorTest {

    private static BallFrame ball(int seq, int over, int n, int bat, int wide, boolean out, int runs, int wk, int legal) {
        var p = new BallFrame.PlayerRef(1, "Arin Vale");
        int total = bat + wide;
        return new BallFrame("ball", seq, new BallFrame.Data(1, 1, over, n, p, p, p,
                new BallFrame.Runs(bat, wide, 0, 0, 0, total), wide == 0,
                out ? new BallFrame.Dismissal(Wicket.CAUGHT, p) : null,
                new BallFrame.Score(runs, wk, legal, 150), "", Instant.EPOCH));
    }

    @Test
    void computesOverTotalsPercentagesAndWickets() {
        var balls = new ArrayList<BallFrame>(List.of(
                ball(1, 1, 1, 4, 0, false, 4, 0, 1), ball(2, 1, 2, 0, 0, false, 4, 0, 2),
                ball(3, 1, 3, 0, 1, false, 5, 0, 2), ball(4, 1, 3, 6, 0, false, 11, 0, 3),
                ball(5, 1, 4, 0, 0, true, 11, 1, 4)));
        var a = AnalyticsCalculator.compute(1, balls);

        assertThat(a.overs()).hasSize(1);
        assertThat(a.overs().getFirst().runs()).isEqualTo(11);
        assertThat(a.overs().getFirst().wickets()).isEqualTo(1);
        assertThat(a.legalBalls()).isEqualTo(4);
        assertThat(a.dotBallPct()).isEqualTo(50.0);      // 2 of 4 legal balls scored nothing
        assertThat(a.boundaryPct()).isEqualTo(50.0);     // a four and a six in 4 legal balls
        assertThat(a.distribution()).containsEntry("extras", 1).containsEntry("wickets", 1).containsEntry("6", 1);
        assertThat(a.wickets()).singleElement().extracting(AnalyticsCalculator.WicketEvent::score).isEqualTo(11);
        assertThat(a.overs().getFirst().requiredRate()).isEqualTo(round(6.0 * 139 / 116));
    }

    @Test
    void emptyInningsIsAllZeros() {
        var a = AnalyticsCalculator.compute(1, List.of());
        assertThat(a.overs()).isEmpty();
        assertThat(a.dotBallPct()).isZero();
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
