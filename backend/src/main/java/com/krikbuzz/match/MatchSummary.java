package com.krikbuzz.match;

public record MatchSummary(String id, TeamView home, TeamView away, String status, int cycle, int innings) {
}
