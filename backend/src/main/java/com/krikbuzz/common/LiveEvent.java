package com.krikbuzz.common;

/** Something to push to everyone watching a match on /ws/events. Publish only after the data is committed. */
public record LiveEvent(String matchId, String type, Object data) {
}
