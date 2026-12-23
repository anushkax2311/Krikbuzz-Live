package com.krikbuzz.ai;

import java.util.Locale;
import java.util.regex.Pattern;

/** Recognises common questions without spending an AI call. */
final class QuestionRouter {

    enum Intent {
        TOP_SCORER, BEST_BOWLER, SCORE, RUN_RATE, REQUIRED, EXTRAS, BOUNDARIES, LAST_OVER, PLAYER,
        HYPOTHETICAL, UNANSWERABLE, UNKNOWN
    }

    private QuestionRouter() {
    }

    static Intent route(String question) {
        String q = question.toLowerCase(Locale.ROOT);
        if (has(q, "what if|suppose|imagine")) return Intent.HYPOTHETICAL;
        // Only the current game is answerable, and nobody knows the future.
        if (has(q, "history|career|ipl|world cup|yesterday|previous match|last match|who will|predict|weather|toss")) {
            return Intent.UNANSWERABLE;
        }
        if (has(q, "top scor|highest scor|most runs|best bat")) return Intent.TOP_SCORER;
        if (has(q, "best bowl|most wickets|top wicket")) return Intent.BEST_BOWLER;
        if (has(q, "required|need to win|needed|target")) return Intent.REQUIRED;
        if (has(q, "run rate")) return Intent.RUN_RATE;
        if (has(q, "extras|wides|no.?balls")) return Intent.EXTRAS;
        if (has(q, "fours|sixes|boundar")) return Intent.BOUNDARIES;
        if (has(q, "last over|previous over")) return Intent.LAST_OVER;
        if (has(q, "what('s| is) the score|current score|score now") || q.strip().startsWith("score")) return Intent.SCORE;
        return Intent.UNKNOWN;
    }

    private static boolean has(String text, String words) {
        return Pattern.compile("\\b(" + words + ")").matcher(text).find();
    }
}
