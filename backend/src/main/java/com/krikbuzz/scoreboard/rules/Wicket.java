package com.krikbuzz.scoreboard.rules;

public enum Wicket {
    BOWLED(true), CAUGHT(true), LBW(true), STUMPED(true), RUN_OUT(false);

    private final boolean creditedToBowler;

    Wicket(boolean creditedToBowler) {
        this.creditedToBowler = creditedToBowler;
    }

    public boolean creditedToBowler() {
        return creditedToBowler;
    }
}
