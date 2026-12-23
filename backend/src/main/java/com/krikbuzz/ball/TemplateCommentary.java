package com.krikbuzz.ball;

import com.krikbuzz.scoreboard.rules.Delivery;

/** One factual line per ball, built only from ball data. Also the fallback when the AI is unavailable. */
final class TemplateCommentary {

    private TemplateCommentary() {
    }

    static String line(String bowler, String striker, Delivery d) {
        String prefix = bowler + " to " + striker + ": ";
        if (d.wicket() != null) {
            return prefix + "OUT, " + d.wicket().name().toLowerCase().replace('_', ' ') + "!";
        }
        if (d.wideRuns() > 0) {
            return prefix + "wide, " + runs(d.wideRuns()) + ".";
        }
        if (d.noBallRuns() > 0) {
            return prefix + "no-ball, " + runs(d.total()) + ". Free hit next.";
        }
        if (d.byeRuns() > 0) {
            return prefix + runs(d.byeRuns()) + " in byes.";
        }
        if (d.legByeRuns() > 0) {
            return prefix + runs(d.legByeRuns()) + " in leg-byes.";
        }
        return prefix + switch (d.batRuns()) {
            case 0 -> "no run.";
            case 4 -> "FOUR!";
            case 6 -> "SIX!";
            default -> runs(d.batRuns()) + ".";
        };
    }

    private static String runs(int n) {
        return n == 1 ? "1 run" : n + " runs";
    }
}
