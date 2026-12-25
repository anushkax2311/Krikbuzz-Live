package com.krikbuzz.ai;

import com.krikbuzz.ball.BallFrame;
import com.krikbuzz.ball.BallService;
import com.krikbuzz.common.Audience;
import com.krikbuzz.common.LiveEvent;
import com.krikbuzz.match.MatchService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Every ball already has a template line. This rewrites them with AI in batches, from a background job,
 * so scoring never waits for the model.
 */
@Service
class CommentaryService {

    private static final int MIN_BATCH = 6;
    private static final int MAX_BATCH = 12;
    /** How far back a slow or recovering model is allowed to catch up. */
    private static final int MAX_BACKLOG = 60;

    private static final String INSTRUCTION = """
            You are a lively cricket commentator. For each ball in the JSON array, write one sentence of at
            most 25 words. Use only what that ball's object says. Never mention scores, records, history,
            crowds, weather, shot direction or anything else that is not in the data.""";

    private static final Map<String, Object> SCHEMA = Map.of("type", "object",
            "properties", Map.of("lines", Map.of("type", "array", "items", Map.of("type", "object",
                    "properties", Map.of("seq", Map.of("type", "integer"), "text", Map.of("type", "string")),
                    "required", List.of("seq", "text")))),
            "required", List.of("lines"));

    private final CommentaryRepository lines;
    private final BallService balls;
    private final MatchService matches;
    private final GeminiClient gemini;
    private final Audience audience;
    private final ApplicationEventPublisher events;
    private final ObjectMapper json;
    private final Map<String, Long> done = new ConcurrentHashMap<>();
    private volatile long pausedUntil;

    CommentaryService(CommentaryRepository lines, BallService balls, MatchService matches, GeminiClient gemini,
            Audience audience, ApplicationEventPublisher events, ObjectMapper json) {
        this.lines = lines;
        this.balls = balls;
        this.matches = matches;
        this.gemini = gemini;
        this.audience = audience;
        this.events = events;
        this.json = json;
    }

    record Line(long seq, int over, int ball, String text, String source) {
    }

    /** One line per ball, newest last: the AI line if it exists, otherwise the template. */
    List<Line> latest(String matchId, int limit) {
        long last = matches.require(matchId).lastSeq();
        var frames = balls.since(matchId, Math.max(0, last - limit));
        var ai = lines.findByMatchIdAndSeqBetween(matchId, Math.max(0, last - limit), Long.MAX_VALUE).stream()
                .collect(Collectors.toMap(Commentary::seq, Commentary::text));
        return frames.stream()
                .map(f -> new Line(f.seq(), f.data().over(), f.data().ball(),
                        ai.getOrDefault(f.seq(), f.data().commentary()), ai.containsKey(f.seq()) ? "AI" : "TEMPLATE"))
                .toList();
    }

    // Fixed delay: a slow call postpones the next one, so requests never pile up (at most 15 a minute).
    @Scheduled(fixedDelay = 4000)
    void generate() {
        if (System.currentTimeMillis() < pausedUntil) {
            return;
        }
        for (String matchId : matches.ids()) {
            // Spend quota only when somebody is there to read it.
            if (audience.isWatched(matchId)) {
                generateFor(matchId);
            }
        }
    }

    private void generateFor(String matchId) {
        long last = matches.require(matchId).lastSeq();
        long from = Math.max(done.getOrDefault(matchId, 0L), last - MAX_BACKLOG);
        if (last - from < MIN_BATCH) {
            return;
        }
        var batch = balls.page(matchId, from, MAX_BATCH);
        var facts = batch.stream().map(CommentaryService::facts).toList();
        switch (gemini.generateInBackground(INSTRUCTION, json.writeValueAsString(facts), SCHEMA)) {
            case GeminiReply.Json reply -> save(matchId, batch, facts, reply.value());
            case GeminiReply.Blocked b -> done.put(matchId, batch.getLast().seq());
            case GeminiReply.Unavailable u -> pausedUntil = System.currentTimeMillis() + 15_000;
        }
    }

    private static Map<String, Object> facts(BallFrame frame) {
        var d = frame.data();
        return Map.of("seq", frame.seq(), "bowler", d.bowler().name(), "batter", d.striker().name(),
                "runsOffBat", d.runs().bat(), "wides", d.runs().wide(), "noBalls", d.runs().noBall(),
                "byes", d.runs().bye(), "legByes", d.runs().legBye(),
                "wicket", d.wicket() == null ? "none" : d.wicket().type().name());
    }

    private void save(String matchId, List<BallFrame> batch, List<Map<String, Object>> facts, JsonNode reply) {
        var ids = balls.ids(matchId, batch.stream().map(BallFrame::seq).toList());
        var saved = new ArrayList<Commentary>();
        for (JsonNode line : reply.path("lines")) {
            long seq = line.path("seq").asLong(-1);
            String text = line.path("text").asString("").strip();
            for (int i = 0; i < batch.size(); i++) {
                var d = batch.get(i).data();
                if (batch.get(i).seq() == seq && !text.isEmpty() && text.length() <= 240
                        && Grounding.ballLineSupported(text, d.runs().bat(), d.wicket() != null,
                                json.writeValueAsString(facts.get(i)))
                        && Grounding.namesSupported(text, List.of(d.bowler().name(), d.striker().name()),
                                matches.playerNames().values())) {
                    saved.add(new Commentary(ids.get(seq), matchId, seq, text));
                }
            }
        }
        lines.saveAll(saved);
        // Also store on the ball, so REST replay and later connections carry the AI line.
        saved.forEach(c -> balls.updateCommentary(matchId, c.seq(), c.text()));
        saved.forEach(c -> events.publishEvent(
                new LiveEvent(matchId, "commentary", Map.of("seq", c.seq(), "text", c.text()))));
        done.put(matchId, batch.getLast().seq());
    }
}
