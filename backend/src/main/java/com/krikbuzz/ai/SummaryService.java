package com.krikbuzz.ai;

import com.krikbuzz.ball.BallService;
import com.krikbuzz.common.InningsCompleted;
import com.krikbuzz.common.LiveEvent;
import com.krikbuzz.innings.InningsService;
import com.krikbuzz.match.MatchService;
import com.krikbuzz.scoreboard.ScorecardService;
import com.krikbuzz.scoreboard.ScorecardView.Batter;
import com.krikbuzz.scoreboard.ScorecardView.Bowler;
import com.krikbuzz.scoreboard.ScorecardView.InningsView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

@Service
class SummaryService {

    private static final Logger log = LoggerFactory.getLogger(SummaryService.class);

    private static final String INSTRUCTION = """
            Write exactly three short highlights of this cricket innings, using only the facts given.
            Do not calculate new numbers and do not add anything that is not in the facts.""";

    private static final Map<String, Object> SCHEMA = Map.of("type", "object",
            "properties", Map.of("highlights", Map.of("type", "array", "items", Map.of("type", "string"),
                    "minItems", 3, "maxItems", 3)),
            "required", List.of("highlights"));

    private final SummaryRepository summaries;
    private final ScorecardService scorecards;
    private final InningsService innings;
    private final BallService balls;
    private final MatchService matches;
    private final GeminiClient gemini;
    private final ApplicationEventPublisher events;
    private final ObjectMapper json;

    SummaryService(SummaryRepository summaries, ScorecardService scorecards, InningsService innings,
            BallService balls, MatchService matches, GeminiClient gemini, ApplicationEventPublisher events,
            ObjectMapper json) {
        this.summaries = summaries;
        this.scorecards = scorecards;
        this.innings = innings;
        this.balls = balls;
        this.matches = matches;
        this.gemini = gemini;
        this.events = events;
        this.json = json;
    }

    record View(int cycle, int innings, SummaryContent content, String source) {
    }

    List<View> recent(String matchId) {
        matches.require(matchId);
        return summaries.findTop6ByMatchIdOrderByInningsIdDesc(matchId).stream()
                .map(s -> new View(s.cycle(), s.number(),
                        json.readValue(s.content(), SummaryContent.class), s.source()))
                .toList();
    }

    // Runs after the commit, on its own thread, so the next ball is not delayed.
    @TransactionalEventListener
    void onInningsCompleted(InningsCompleted event) {
        Thread.startVirtualThread(() -> {
            try {
                summarise(event);
            } catch (RuntimeException e) {
                log.error("Summary failed for {}", event, e);
            }
        });
    }

    private void summarise(InningsCompleted event) {
        InningsView view = scorecards.innings(event.matchId(), event.cycle(), event.number());
        long inningsId = innings.id(event.matchId(), event.cycle(), event.number());
        var batting = view.batting().stream().sorted(Comparator.comparingInt(Batter::runs).reversed()).limit(3)
                .map(b -> "%s scored %d off %d balls".formatted(b.name(), b.runs(), b.balls())).toList();
        var bowling = view.bowling().stream()
                .sorted(Comparator.comparingInt(Bowler::wickets).reversed().thenComparingInt(Bowler::runs)).limit(3)
                .map(b -> "%s took %d for %d".formatted(b.name(), b.wickets(), b.runs())).toList();
        var turning = turningPoints(inningsId);
        var highlights = new ArrayList<>(List.of(
                "%d for %d in %s overs".formatted(view.runs(), view.wickets(), view.overs()),
                batting.getFirst(), bowling.getFirst()));
        var content = new SummaryContent(highlights, batting, bowling, turning);
        String source = "TEMPLATE";

        String facts = json.writeValueAsString(content);
        if (gemini.generateInBackground(INSTRUCTION, facts, SCHEMA) instanceof GeminiReply.Json reply) {
            List<String> ai = new ArrayList<>();
            reply.value().path("highlights").forEach(h -> ai.add(h.asString("")));
            if (ai.size() == 3 && ai.stream().allMatch(h -> !h.isBlank() && Grounding.numbersSupported(h, facts))) {
                content = new SummaryContent(ai, batting, bowling, turning);
                source = "AI";
            }
        }
        summaries.save(new Summary(inningsId, event.matchId(), event.cycle(), event.number(),
                json.writeValueAsString(content), source));
        events.publishEvent(new LiveEvent(event.matchId(), "summary",
                new View(event.cycle(), event.number(), content, source)));
    }

    /** The most expensive over and any over with two or more wickets. */
    private List<String> turningPoints(long inningsId) {
        var overs = balls.overTotals(inningsId);
        var points = new ArrayList<String>();
        overs.stream().max(Comparator.comparingLong(o -> o.runs()))
                .ifPresent(o -> points.add("Over %d produced %d runs".formatted(o.over(), o.runs())));
        overs.stream().filter(o -> o.wickets() >= 2)
                .forEach(o -> points.add("%d wickets fell in over %d".formatted(o.wickets(), o.over())));
        return points;
    }
}
