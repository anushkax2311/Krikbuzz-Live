package com.krikbuzz.analytics;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class WinModelTest {

    @Test
    void outcomeProbabilitiesSumToOne() {
        assertThat(OutcomeModel.OUTCOMES.stream().mapToDouble(OutcomeModel.Outcome::p).sum()).isCloseTo(1.0, org.assertj.core.data.Offset.offset(1e-9));
    }

    @Test
    void chaseIsMonotonic() {
        assertThat(WinModel.chase(120, 0, 0)).isEqualTo(1.0);
        assertThat(WinModel.chase(120, 0, 120)).isGreaterThan(WinModel.chase(120, 0, 180));
        assertThat(WinModel.chase(60, 3, 60)).isLessThan(WinModel.chase(60, 1, 60));
        assertThat(WinModel.chase(0, 0, 1)).isZero();
    }

    @Test
    void firstInningsProjectionMatchesTheSimulator() {
        var start = WinModel.evaluate(new WinModel.Situation(1, 0, 0, 0, null));
        assertThat(start.projectedScore()).isBetween(158.0, 165.0);   // simulator averages about 161
        assertThat(start.battingWin()).isBetween(0.44, 0.52);         // two equal sides
    }
}
