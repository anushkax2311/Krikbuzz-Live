package com.krikbuzz.websocket;

/** A ball already serialised, so it is turned into JSON once however many clients receive it. */
record Frame(long seq, String json) {
}
