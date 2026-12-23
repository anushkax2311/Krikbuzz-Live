package com.krikbuzz.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.krikbuzz.ai.QuestionRouter.Intent;
import org.junit.jupiter.api.Test;

class GroundingAndRoutingTest {

    @Test
    void rejectsInventedEvents() {
        String facts = "{\"runsOffBat\":1}";
        assertThat(Grounding.ballLineSupported("A quick 1 to the batter.", 1, false, facts)).isTrue();
        assertThat(Grounding.ballLineSupported("Smashed for six!", 1, false, facts)).isFalse();
        assertThat(Grounding.ballLineSupported("He is out!", 1, false, facts)).isFalse();
        assertThat(Grounding.ballLineSupported("That brings up 50.", 1, false, facts)).isFalse();
    }

    @Test
    void routesQuestions() {
        assertThat(QuestionRouter.route("Who is the top scorer?")).isEqualTo(Intent.TOP_SCORER);
        assertThat(QuestionRouter.route("Who is the top scorer in IPL history?")).isEqualTo(Intent.UNANSWERABLE);
        assertThat(QuestionRouter.route("What if the next over goes for 15 runs?")).isEqualTo(Intent.HYPOTHETICAL);
        assertThat(QuestionRouter.route("Who will win?")).isEqualTo(Intent.UNANSWERABLE);
        assertThat(QuestionRouter.route("What is the score?")).isEqualTo(Intent.SCORE);
        assertThat(QuestionRouter.route("What did he eat?")).isEqualTo(Intent.UNKNOWN);
    }
}
