package com.krikbuzz.fanpulse;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Counts only what fans actually did. With no activity every number is zero. */
final class PulseCalculator {

    private PulseCalculator() {
    }

    record Minute(Instant minute, int count) {
    }

    record Sentiment(long positive, long neutral, long negative) {
    }

    record Pulse(int windowMinutes, long totalReactions, long reactionsLastMinute, Map<String, Long> reactions,
            Sentiment sentiment, List<Minute> perMinute) {
    }

    static Pulse compute(List<ReactionType> types, List<Instant> times, Map<String, Long> chatSentiment,
            Instant now, int windowMinutes) {
        var counts = new EnumMap<ReactionType, Long>(ReactionType.class);
        for (ReactionType t : ReactionType.values()) {
            counts.put(t, 0L);
        }
        types.forEach(t -> counts.merge(t, 1L, Long::sum));

        // Reactions and chat messages both vote on mood, so the bar reflects everything fans said or tapped.
        long positive = chatSentiment.getOrDefault("POSITIVE", 0L);
        long neutral = chatSentiment.getOrDefault("NEUTRAL", 0L);
        long negative = chatSentiment.getOrDefault("NEGATIVE", 0L);
        for (var e : counts.entrySet()) {
            switch (e.getKey().sentiment()) {
                case "POSITIVE" -> positive += e.getValue();
                case "NEGATIVE" -> negative += e.getValue();
                default -> neutral += e.getValue();
            }
        }

        Instant thisMinute = now.truncatedTo(ChronoUnit.MINUTES);
        var buckets = new ArrayList<Minute>();
        for (int i = windowMinutes - 1; i >= 0; i--) {
            Instant start = thisMinute.minus(Duration.ofMinutes(i));
            int n = (int) times.stream().filter(t -> !t.isBefore(start) && t.isBefore(start.plus(Duration.ofMinutes(1)))).count();
            buckets.add(new Minute(start, n));
        }
        long lastMinute = times.stream().filter(t -> t.isAfter(now.minusSeconds(60)) && !t.isAfter(now)).count();

        Map<String, Long> byType = new LinkedHashMap<>();
        counts.forEach((k, v) -> byType.put(k.name(), v));
        return new Pulse(windowMinutes, types.size(), lastMinute, byType, new Sentiment(positive, neutral, negative), buckets);
    }
}
