package com.krikbuzz.moderation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class LocalRulesTest {

    private final LocalRules rules = new LocalRules(List.of("# comment", "idiot", "kill yourself"));

    @Test
    void blocksAbuseIncludingSimpleDisguises() {
        for (String text : List.of("you IDIOT", "1d10t", "idiiiiot!", "kill   yourself", "see http://x.com",
                "visit spam.xyz", "a".repeat(20))) {
            assertThat(rules.violation(text)).as(text).isPresent();
        }
    }

    @Test
    void allowsNormalCricketTalk() {
        for (String text : List.of("What a brilliant six!", "That was idiotic bowling", "100 off 50, wow",
                "He was run out. Terrible.")) {
            assertThat(rules.violation(text)).as(text).isEmpty();
        }
    }
}
