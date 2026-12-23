package com.krikbuzz.analytics;

/** Everything in here is hypothetical, which the response states itself so no client can mistake it for fact. */
public record WhatIfResult(boolean hypothetical, String disclaimer, String scenario, Snapshot actual,
        Snapshot ifThisHappens) {

    public record Snapshot(int runs, int wickets, String overs, double battingWinPct, Double projectedScore) {
    }
}
