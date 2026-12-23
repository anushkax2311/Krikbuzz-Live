package com.krikbuzz.ball;

import com.krikbuzz.scoreboard.rules.Delivery;
import com.krikbuzz.scoreboard.rules.InningsState;

public record NewBall(String matchId, long inningsId, int cycle, int inningsNo, long seq,
        InningsState before, Delivery delivery, InningsState after, Long dismissedId) {
}
