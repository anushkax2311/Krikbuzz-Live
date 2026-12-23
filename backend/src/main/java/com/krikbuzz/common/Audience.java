package com.krikbuzz.common;

/** Lets background work ask whether anyone is watching, without depending on the WebSocket module. */
public interface Audience {
    boolean isWatched(String matchId);
}
