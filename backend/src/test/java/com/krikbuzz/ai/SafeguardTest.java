package com.krikbuzz.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class SafeguardTest {

    private static final List<String> SQUAD = List.of("Kabir Sol", "Arin Vale", "Milan Drew");

    @Test
    void findsPlayersByPartOfTheirName() {
        assertThat(PlayerMatcher.find("How many runs has Kabir scored?", SQUAD)).contains("Kabir Sol");
        assertThat(PlayerMatcher.find("vale's wickets?", SQUAD)).contains("Arin Vale");
        assertThat(PlayerMatcher.find("Is the solution obvious?", SQUAD)).isEmpty();
    }

    @Test
    void rejectsNamesThatAreNotOnTheBall() {
        var onBall = List.of("Arin Vale", "Kabir Sol");
        assertThat(Grounding.namesSupported("Vale keeps Sol quiet.", onBall, SQUAD)).isTrue();
        assertThat(Grounding.namesSupported("Drew watches from the other end.", onBall, SQUAD)).isFalse();
        assertThat(Grounding.namesSupported("A shot worthy of Kohli.", onBall, SQUAD)).isFalse();
    }

    @Test
    void budgetReservesRoomForUsers() {
        var budget = new RequestBudget(3, 1);
        assertThat(budget.tryAcquire(true, 0)).isTrue();
        assertThat(budget.tryAcquire(true, 0)).isTrue();
        assertThat(budget.tryAcquire(true, 0)).isFalse();
        assertThat(budget.tryAcquire(false, 0)).isTrue();
        assertThat(budget.tryAcquire(false, 0)).isFalse();
        assertThat(budget.tryAcquire(true, 60_000)).isTrue();
    }

    @Test
    void breakerOpensAfterRepeatedFailures() {
        var breaker = new CircuitBreaker(3, 1000);
        breaker.failure(0);
        breaker.failure(0);
        assertThat(breaker.allows(0)).isTrue();
        breaker.failure(0);
        assertThat(breaker.allows(999)).isFalse();
        assertThat(breaker.allows(1000)).isTrue();
    }
}
