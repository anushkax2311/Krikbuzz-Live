package com.krikbuzz.innings;

import com.krikbuzz.scoreboard.rules.InningsState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "innings")
public class Innings {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "match_id") private String matchId;
    private int cycle;
    private int number;
    @Column(name = "batting_team_id") private long battingTeamId;
    @Column(name = "bowling_team_id") private long bowlingTeamId;
    private int runs;
    private int wickets;
    @Column(name = "legal_balls") private int legalBalls;
    private Integer target;
    @Column(name = "striker_id") private long strikerId;
    @Column(name = "non_striker_id") private long nonStrikerId;
    @Column(name = "bowler_id") private long bowlerId;
    @Column(name = "free_hit") private boolean freeHit;
    @Column(name = "over_conceded") private int overConceded;
    @Column(name = "completed_at") private Instant completedAt;

    protected Innings() {
    }

    Innings(String matchId, int cycle, int number, long battingTeamId, long bowlingTeamId, InningsState start) {
        this.matchId = matchId;
        this.cycle = cycle;
        this.number = number;
        this.battingTeamId = battingTeamId;
        this.bowlingTeamId = bowlingTeamId;
        this.target = start.target();
        update(start);
    }

    void update(InningsState s) {
        runs = s.runs();
        wickets = s.wickets();
        legalBalls = s.legalBalls();
        strikerId = s.strikerId();
        nonStrikerId = s.nonStrikerId();
        bowlerId = s.bowlerId();
        freeHit = s.freeHit();
        overConceded = s.overConceded();
        if (s.complete() && completedAt == null) {
            completedAt = Instant.now();
        }
    }

    public Long id() { return id; }
    public int cycle() { return cycle; }
    public int number() { return number; }
    public long battingTeamId() { return battingTeamId; }
    public long bowlingTeamId() { return bowlingTeamId; }
    public int runs() { return runs; }
    public int wickets() { return wickets; }
    public int legalBalls() { return legalBalls; }
    public Integer target() { return target; }
    public long strikerId() { return strikerId; }
    public long nonStrikerId() { return nonStrikerId; }
    public long bowlerId() { return bowlerId; }
    public boolean freeHit() { return freeHit; }
    public int overConceded() { return overConceded; }
    public boolean completed() { return completedAt != null; }
}
