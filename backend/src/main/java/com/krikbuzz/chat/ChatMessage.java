package com.krikbuzz.chat;

import com.krikbuzz.moderation.Verdict;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "chat_messages")
class ChatMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "match_id") private String matchId;
    @Column(name = "user_id") private long userId;
    private String text;
    private String sentiment;
    @Column(name = "moderation_source") private String moderationSource;
    @Column(name = "created_at") private Instant createdAt;

    protected ChatMessage() {
    }

    ChatMessage(String matchId, long userId, String text, Verdict verdict) {
        this.matchId = matchId;
        this.userId = userId;
        this.text = text;
        this.sentiment = verdict.sentiment().name();
        this.moderationSource = verdict.source().name();
        this.createdAt = Instant.now();
    }

    long userId() { return userId; }

    ChatView toView(String userName) {
        return new ChatView(id, userId, userName, text, sentiment, createdAt);
    }
}
