package com.krikbuzz.analytics;

public record WinProbability(String label, String model, int innings, long battingTeamId, long bowlingTeamId,
        double battingWinPct, double bowlingWinPct, Double projectedScore, Inputs inputs, String explanation) {

    public record Inputs(int runs, int wickets, String oversBowled, String oversRemaining, double currentRunRate,
            Double requiredRunRate, Integer target) {
    }
}
