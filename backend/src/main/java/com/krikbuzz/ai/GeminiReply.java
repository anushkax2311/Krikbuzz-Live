package com.krikbuzz.ai;

import tools.jackson.databind.JsonNode;

/** Callers must handle all three outcomes; the compiler checks that they do. */
public sealed interface GeminiReply {

    record Json(JsonNode value) implements GeminiReply {
    }

    /** Gemini's own safety filter refused the input. */
    record Blocked() implements GeminiReply {
    }

    /** No key, timeout, rate limit or a malformed answer. */
    record Unavailable(String reason) implements GeminiReply {
    }
}
