package com.krikbuzz.ball;

import com.krikbuzz.scoreboard.rules.Wicket;
import java.time.Instant;

/** The wire format shared by REST replay and the WebSocket. */
public record BallFrame(String type, long seq, Data data) {

    public record Data(int cycle, int innings, int over, int ball, PlayerRef striker, PlayerRef nonStriker,
            PlayerRef bowler, Runs runs, boolean legal, Dismissal wicket, Score score,
            String commentary, Instant createdAt) {
    }

    public record PlayerRef(long id, String name) {
    }

    public record Runs(int bat, int wide, int noBall, int bye, int legBye, int total) {
    }

    public record Dismissal(Wicket type, PlayerRef player) {
    }

    public record Score(int runs, int wickets, int legalBalls, Integer target) {
    }
}
