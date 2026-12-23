package com.krikbuzz.analytics;

import java.util.ArrayList;
import java.util.List;

/**
 * The probability of each kind of delivery. These match the constants in the ball simulator, so on the demo
 * match the model describes the process that really generates the balls. On a real match they would be fitted
 * from data. Strike rotation, free hits and bowler quality are not modelled.
 */
final class OutcomeModel {

    record Outcome(double p, int runs, boolean legal, boolean wicket) {
    }

    static final List<Outcome> OUTCOMES = build();

    private OutcomeModel() {
    }

    private static List<Outcome> build() {
        double[][] bat = {{0, .36}, {1, .37}, {2, .09}, {3, .01}, {4, .11}, {6, .06}};
        var list = new ArrayList<Outcome>();
        list.add(new Outcome(.036, 1, false, false));          // wide
        list.add(new Outcome(.004, 2, false, false));          // wide with an extra run
        for (double[] b : bat) {
            list.add(new Outcome(.008 * b[1], 1 + (int) b[0], false, false));   // no-ball: penalty plus bat runs
        }
        list.add(new Outcome(.030, 1, true, false));           // bye or leg-bye
        list.add(new Outcome(.050, 0, true, true));            // wicket
        for (double[] b : bat) {
            list.add(new Outcome(.872 * b[1], (int) b[0], true, false));
        }
        return List.copyOf(list);
    }
}
