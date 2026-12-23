package com.krikbuzz.analytics;

/**
 * Win probability by exact dynamic programming over (balls left, wickets lost, runs needed).
 * No randomness and no AI: the same situation always gives the same answer.
 */
final class WinModel {

    static final int BALLS = 120;
    static final int WICKETS = 10;
    private static final int MAX_NEED = 450;
    private static final int MAX_RUNS = 500;

    /** CHASE[b][w][n]: chance the chasing side scores n more runs with b balls and 10-w wickets left. */
    private static final double[][][] CHASE = buildChase();

    private WinModel() {
    }

    record Situation(int innings, int runs, int wickets, int legalBalls, Integer target) {
    }

    /** battingWin is the chance that the side currently batting wins. */
    record Result(double battingWin, Double projectedScore) {
    }

    static Result evaluate(Situation s) {
        if (s.innings() == 2 && s.target() != null) {
            return new Result(chase(BALLS - s.legalBalls(), s.wickets(), s.target() - s.runs()), null);
        }
        double[] finalScore = finalScoreDistribution(s);
        double win = 0;
        double mean = 0;
        for (int score = 0; score <= MAX_RUNS; score++) {
            win += finalScore[score] * (1 - chase(BALLS, 0, score + 1));
            mean += finalScore[score] * score;
        }
        return new Result(win, mean);
    }

    static double chase(int ballsLeft, int wickets, int needed) {
        if (needed <= 0) return 1;
        if (ballsLeft <= 0 || wickets >= WICKETS || needed > MAX_NEED) return 0;
        return CHASE[ballsLeft][wickets][needed];
    }

    private static double[][][] buildChase() {
        var table = new double[BALLS + 1][WICKETS + 1][MAX_NEED + 1];
        for (int b = 1; b <= BALLS; b++) {
            for (int w = 0; w < WICKETS; w++) {
                for (int n = 1; n <= MAX_NEED; n++) {
                    double v = 0;
                    for (var o : OutcomeModel.OUTCOMES) {
                        int left = n - o.runs();
                        double next = left <= 0 ? 1
                                : o.legal() ? table[b - 1][w + (o.wicket() ? 1 : 0)][left]
                                // An illegal delivery uses no ball: same b and w, fewer runs needed, already computed.
                                : table[b][w][left];
                        v += o.p() * next;
                    }
                    table[b][w][n] = v;
                }
            }
        }
        return table;
    }

    /** Spreads the probability of every possible final score from the current state forward. */
    private static double[] finalScoreDistribution(Situation s) {
        var result = new double[MAX_RUNS + 1];
        double[][] current = new double[WICKETS + 1][MAX_RUNS + 1];
        current[s.wickets()][Math.min(s.runs(), MAX_RUNS)] = 1;
        for (int b = BALLS - s.legalBalls(); b >= 0; b--) {
            double[][] next = new double[WICKETS + 1][MAX_RUNS + 1];
            for (int w = 0; w <= WICKETS; w++) {
                for (int r = 0; r <= MAX_RUNS; r++) {
                    double mass = current[w][r];
                    if (mass == 0) continue;
                    if (b == 0 || w == WICKETS) {
                        result[r] += mass;
                        continue;
                    }
                    for (var o : OutcomeModel.OUTCOMES) {
                        int nr = Math.min(MAX_RUNS, r + o.runs());
                        if (o.legal()) {
                            next[w + (o.wicket() ? 1 : 0)][nr] += mass * o.p();
                        } else {
                            current[w][nr] += mass * o.p();   // same layer, higher runs, visited later
                        }
                    }
                }
            }
            current = next;
        }
        return result;
    }
}
