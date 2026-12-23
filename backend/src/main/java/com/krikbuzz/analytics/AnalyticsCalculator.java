package com.krikbuzz.analytics;

import com.krikbuzz.ball.BallFrame;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns one innings' stored balls into chart data. Pure arithmetic: no database, no AI. */
public final class AnalyticsCalculator {

    private AnalyticsCalculator() {
    }

    /**
     * @param momentum average runs per over across the last three overs, minus the innings run rate so far.
     *                 Positive means the innings is accelerating.
     */
    public record OverStat(int over, int runs, int wickets, int cumulativeRuns, double runRate,
            double momentum, Double requiredRate) {
    }

    public record WicketEvent(int over, int ball, String type, String batter, int score) {
    }

    public record Analytics(int innings, Integer target, int legalBalls, List<OverStat> overs,
            List<WicketEvent> wickets, Map<String, Integer> distribution, double dotBallPct, double boundaryPct) {
    }

    public static Analytics compute(int innings, List<BallFrame> balls) {
        Map<Integer, List<BallFrame>> byOver = new LinkedHashMap<>();
        balls.forEach(b -> byOver.computeIfAbsent(b.data().over(), k -> new ArrayList<>()).add(b));

        List<OverStat> overs = new ArrayList<>();
        List<Integer> perOver = new ArrayList<>();
        byOver.forEach((over, list) -> {
            int runs = list.stream().mapToInt(b -> b.data().runs().total()).sum();
            int wickets = (int) list.stream().filter(b -> b.data().wicket() != null).count();
            var end = list.getLast().data().score();
            perOver.add(runs);
            double rate = rate(end.runs(), end.legalBalls());
            double recent = perOver.subList(Math.max(0, perOver.size() - 3), perOver.size()).stream()
                    .mapToInt(Integer::intValue).average().orElse(0);
            Double required = end.target() == null ? null
                    : end.legalBalls() >= 120 ? null : round(rate(Math.max(0, end.target() - end.runs()), 120 - end.legalBalls()));
            overs.add(new OverStat(over, runs, wickets, end.runs(), round(rate), round(recent - rate), required));
        });

        List<WicketEvent> wickets = balls.stream().filter(b -> b.data().wicket() != null)
                .map(b -> new WicketEvent(b.data().over(), b.data().ball(), b.data().wicket().type().name(),
                        b.data().wicket().player().name(), b.data().score().runs()))
                .toList();

        Map<String, Integer> distribution = new LinkedHashMap<>();
        for (String key : List.of("0", "1", "2", "3", "4", "6", "extras", "wickets")) {
            distribution.put(key, 0);
        }
        int legal = 0;
        int dots = 0;
        int boundaries = 0;
        for (BallFrame b : balls) {
            var d = b.data();
            String key = d.wicket() != null ? "wickets"
                    : d.runs().wide() + d.runs().noBall() + d.runs().bye() + d.runs().legBye() > 0 ? "extras"
                    : d.runs().bat() == 5 || d.runs().bat() > 6 ? "extras" : Integer.toString(d.runs().bat());
            distribution.merge(key, 1, Integer::sum);
            if (d.legal()) {
                legal++;
                dots += d.runs().total() == 0 ? 1 : 0;
            }
            boundaries += d.runs().bat() == 4 || d.runs().bat() == 6 ? 1 : 0;
        }
        Integer target = balls.isEmpty() ? null : balls.getLast().data().score().target();
        return new Analytics(innings, target, balls.isEmpty() ? 0 : balls.getLast().data().score().legalBalls(),
                overs, wickets, distribution, legal == 0 ? 0 : round(100.0 * dots / legal),
                legal == 0 ? 0 : round(100.0 * boundaries / legal));
    }

    private static double rate(int runs, int balls) {
        return balls == 0 ? 0 : 6.0 * runs / balls;
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
