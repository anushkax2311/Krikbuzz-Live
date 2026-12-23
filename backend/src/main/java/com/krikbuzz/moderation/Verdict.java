package com.krikbuzz.moderation;

public record Verdict(boolean allowed, String reason, Sentiment sentiment, Source source) {

    public enum Source { AI, RULES }
}
