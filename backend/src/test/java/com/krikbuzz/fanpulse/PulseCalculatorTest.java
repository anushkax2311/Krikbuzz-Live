package com.krikbuzz.fanpulse;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PulseCalculatorTest {

    private final Instant now = Instant.parse("2026-12-23T10:00:30Z");

    @Test
    void emptyActivityIsAllZeros() {
        var p = PulseCalculator.compute(List.of(), List.of(), Map.of(), now, 10);
        assertThat(p.totalReactions()).isZero();
        assertThat(p.sentiment()).isEqualTo(new PulseCalculator.Sentiment(0, 0, 0));
        assertThat(p.perMinute()).hasSize(10).allMatch(m -> m.count() == 0);
    }

    @Test
    void countsReactionsMoodAndMinutes() {
        var types = List.of(ReactionType.FIRE, ReactionType.FIRE, ReactionType.SAD, ReactionType.WOW);
        var times = List.of(Instant.parse("2026-12-23T10:00:10Z"), Instant.parse("2026-12-23T10:00:20Z"),
                Instant.parse("2026-12-23T09:58:10Z"), Instant.parse("2026-12-23T09:50:10Z"));
        var p = PulseCalculator.compute(types, times, Map.of("POSITIVE", 3L, "NEGATIVE", 1L), now, 10);

        assertThat(p.reactions()).containsEntry("FIRE", 2L).containsEntry("SAD", 1L);
        assertThat(p.sentiment()).isEqualTo(new PulseCalculator.Sentiment(5, 1, 2));   // chat votes plus reactions
        assertThat(p.reactionsLastMinute()).isEqualTo(2);
        assertThat(p.perMinute().getLast().count()).isEqualTo(2);                      // the 10:00 minute
        assertThat(p.perMinute().get(7).count()).isEqualTo(1);                         // the 09:58 minute
    }
}
