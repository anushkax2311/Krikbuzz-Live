package com.krikbuzz.scoreboard.rules;

/**
 * What happened on one delivery, before it is applied to the score.
 * noBallRuns is the one-run penalty; runs off the bat or byes from a no-ball go in their own fields.
 * wideRuns includes the penalty plus anything the batters ran.
 */
public record Delivery(int batRuns, int wideRuns, int noBallRuns, int byeRuns, int legByeRuns, Wicket wicket) {

    public Delivery {
        if (batRuns < 0 || wideRuns < 0 || byeRuns < 0 || legByeRuns < 0 || noBallRuns < 0 || noBallRuns > 1) {
            throw new IllegalArgumentException("Runs cannot be negative and the no-ball penalty is one run");
        }
        if (wideRuns > 0 && (noBallRuns > 0 || batRuns > 0 || byeRuns > 0 || legByeRuns > 0)) {
            throw new IllegalArgumentException("A wide cannot carry other kinds of runs");
        }
        if (wicket != null && wideRuns > 0 && wicket != Wicket.STUMPED && wicket != Wicket.RUN_OUT) {
            throw new IllegalArgumentException("Only stumped or run out is possible on a wide");
        }
        if (wicket != null && noBallRuns > 0 && wicket != Wicket.RUN_OUT) {
            throw new IllegalArgumentException("Only run out is possible on a no-ball");
        }
    }

    public boolean legal() {
        return wideRuns == 0 && noBallRuns == 0;
    }

    public int total() {
        return batRuns + wideRuns + noBallRuns + byeRuns + legByeRuns;
    }

    /** Byes and leg-byes are not charged to the bowler. */
    public int chargedToBowler() {
        return batRuns + wideRuns + noBallRuns;
    }

    /** Runs physically run (or boundaries), which decide whether the batters swapped ends. */
    public int runsCrossed() {
        return batRuns + byeRuns + legByeRuns + Math.max(0, wideRuns - 1);
    }
}
