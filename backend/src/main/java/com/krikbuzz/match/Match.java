package com.krikbuzz.match;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "matches")
public class Match {
    @Id private String id;
    @Column(name = "home_team_id") private long homeTeamId;
    @Column(name = "away_team_id") private long awayTeamId;
    private String status;
    private int cycle;
    @Column(name = "current_innings") private int currentInnings;
    @Column(name = "last_seq") private long lastSeq;
    @Column(name = "next_ball_at") private Instant nextBallAt;
    @Column(name = "sim_seed") private long simSeed;

    protected Match() {
    }

    public String id() { return id; }
    public long homeTeamId() { return homeTeamId; }
    public long awayTeamId() { return awayTeamId; }
    public String status() { return status; }
    public int cycle() { return cycle; }
    public int currentInnings() { return currentInnings; }
    public long lastSeq() { return lastSeq; }
    public long simSeed() { return simSeed; }

    /** Only safe while this row is locked. */
    public long takeNextSeq() { return ++lastSeq; }

    public void scheduleNextBall(Instant at) { this.nextBallAt = at; }

    /** After innings 1 comes innings 2; after innings 2 the demo starts a new game. */
    public void advanceInnings() {
        if (currentInnings == 1) {
            currentInnings = 2;
        } else {
            currentInnings = 1;
            cycle++;
        }
    }

    /** Teams take turns to bat first. */
    public long battingTeamId() {
        boolean homeFirst = cycle % 2 == 1;
        return (currentInnings == 1) == homeFirst ? homeTeamId : awayTeamId;
    }

    public long bowlingTeamId() {
        return battingTeamId() == homeTeamId ? awayTeamId : homeTeamId;
    }
}
