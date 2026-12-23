package com.krikbuzz.chat;

import java.time.Instant;

public record ChatView(long id, long userId, String name, String text, String sentiment, Instant createdAt) {
}
