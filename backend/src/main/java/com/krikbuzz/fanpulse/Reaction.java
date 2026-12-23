package com.krikbuzz.fanpulse;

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
@Table(name = "reactions")
class Reaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "match_id") private String matchId;
    @Column(name = "user_id") private long userId;
    @Enumerated(EnumType.STRING) private ReactionType type;
    @Column(name = "created_at") private Instant createdAt;

    protected Reaction() {
    }

    Reaction(String matchId, long userId, ReactionType type) {
        this.matchId = matchId;
        this.userId = userId;
        this.type = type;
        this.createdAt = Instant.now();
    }

    ReactionType type() { return type; }
    Instant createdAt() { return createdAt; }
}
