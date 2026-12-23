package com.krikbuzz.fanpulse;

public enum ReactionType {
    FIRE("POSITIVE"), CLAP("POSITIVE"), WOW("NEUTRAL"), LAUGH("NEUTRAL"), SAD("NEGATIVE"), ANGRY("NEGATIVE");

    private final String sentiment;

    ReactionType(String sentiment) {
        this.sentiment = sentiment;
    }

    public String sentiment() {
        return sentiment;
    }
}
