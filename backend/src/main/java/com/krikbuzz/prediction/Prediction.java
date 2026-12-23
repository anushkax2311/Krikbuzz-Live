package com.krikbuzz.prediction;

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
@Table(name = "predictions")
class Prediction {

    enum Status { OPEN, SCORED, VOID }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id") private long userId;
    @Column(name = "match_id") private String matchId;
    private int cycle;
    @Column(name = "innings_no") private int inningsNo;
    @Column(name = "over_no") private int overNo;
    @Enumerated(EnumType.STRING) private Bucket bucket;
    @Enumerated(EnumType.STRING) private Status status;
    private int points;
    @Column(name = "created_at") private Instant createdAt;

    protected Prediction() {
    }

    Prediction(long userId, String matchId, int cycle, int inningsNo, int overNo, Bucket bucket) {
        this.userId = userId;
        this.matchId = matchId;
        this.cycle = cycle;
        this.inningsNo = inningsNo;
        this.overNo = overNo;
        this.bucket = bucket;
        this.status = Status.OPEN;
        this.createdAt = Instant.now();
    }

    void score(int runsInOver) {
        points = bucket.points(runsInOver);
        status = Status.SCORED;
    }

    void voidIt() {
        status = Status.VOID;
    }

    PredictionView toView() {
        return new PredictionView(id, cycle, inningsNo, overNo, bucket.label(), status.name(), points);
    }
}
