package com.krikbuzz.scoreboard;

import java.util.List;

public record ScorecardView(String matchId, int cycle, List<InningsView> innings) {

    public record InningsView(int number, long battingTeamId, int runs, int wickets, int legalBalls,
            String overs, int extras, Integer target, double runRate, Double requiredRunRate,
            boolean completed, long strikerId, long nonStrikerId, long bowlerId,
            List<Batter> batting, List<Bowler> bowling) {
    }

    public record Batter(long playerId, String name, int runs, int balls, int fours, int sixes,
            double strikeRate, String dismissal) {
    }

    public record Bowler(long playerId, String name, String overs, int maidens, int runs, int wickets,
            double economy) {
    }
}
