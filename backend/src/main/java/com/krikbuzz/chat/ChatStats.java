package com.krikbuzz.chat;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

/** The one thing other modules may ask the chat module for: how fans feel, never what they wrote. */
@Service
public class ChatStats {

    private final ChatRepository messages;

    ChatStats(ChatRepository messages) {
        this.messages = messages;
    }

    public Map<String, Long> sentimentSince(String matchId, Instant since) {
        Map<String, Long> counts = new HashMap<>();
        messages.sentimentCounts(matchId, since).forEach(row -> counts.put((String) row[0], (Long) row[1]));
        return counts;
    }
}
