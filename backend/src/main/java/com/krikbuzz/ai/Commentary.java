package com.krikbuzz.ai;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "commentary")
class Commentary {
    @Id @Column(name = "ball_id") private Long ballId;
    @Column(name = "match_id") private String matchId;
    private long seq;
    private String text;

    protected Commentary() {
    }

    Commentary(long ballId, String matchId, long seq, String text) {
        this.ballId = ballId;
        this.matchId = matchId;
        this.seq = seq;
        this.text = text;
    }

    long seq() { return seq; }
    String text() { return text; }
}
