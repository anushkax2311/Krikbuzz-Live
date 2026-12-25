package com.krikbuzz.ball;

import com.krikbuzz.scoreboard.rules.Delivery;
import com.krikbuzz.scoreboard.rules.InningsState;
import com.krikbuzz.scoreboard.rules.Wicket;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Cricket data is append-only. Only the commentary text is ever rewritten. */
@Entity
@Table(name = "balls")
class Ball {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "match_id") String matchId;
    @Column(name = "innings_id") long inningsId;
    int cycle;
    @Column(name = "innings_no") int inningsNo;
    long seq;
    @Column(name = "over_no") int overNo;
    @Column(name = "ball_in_over") int ballInOver;
    @Column(name = "striker_id") long strikerId;
    @Column(name = "non_striker_id") long nonStrikerId;
    @Column(name = "bowler_id") long bowlerId;
    @Column(name = "bat_runs") int batRuns;
    @Column(name = "wide_runs") int wideRuns;
    @Column(name = "noball_runs") int noBallRuns;
    @Column(name = "bye_runs") int byeRuns;
    @Column(name = "legbye_runs") int legByeRuns;
    @Column(name = "is_legal") boolean legal;
    @Enumerated(EnumType.STRING) @Column(name = "wicket_type") Wicket wicket;
    @Column(name = "dismissed_id") Long dismissedId;
    @Column(name = "score_runs") int scoreRuns;
    @Column(name = "score_wickets") int scoreWickets;
    @Column(name = "score_legal_balls") int scoreLegalBalls;
    Integer target;
    @Column(name = "template_text") String commentary;
    @Column(name = "created_at") Instant createdAt;

    protected Ball() {
    }

    Long id() {
        return id;
    }

    Ball(NewBall b, String commentary) {
        InningsState before = b.before();
        InningsState after = b.after();
        Delivery d = b.delivery();
        this.matchId = b.matchId();
        this.inningsId = b.inningsId();
        this.cycle = b.cycle();
        this.inningsNo = b.inningsNo();
        this.seq = b.seq();
        this.overNo = before.currentOver();
        this.ballInOver = before.legalBalls() % InningsState.BALLS_PER_OVER + 1;
        this.strikerId = before.strikerId();
        this.nonStrikerId = before.nonStrikerId();
        this.bowlerId = before.bowlerId();
        this.batRuns = d.batRuns();
        this.wideRuns = d.wideRuns();
        this.noBallRuns = d.noBallRuns();
        this.byeRuns = d.byeRuns();
        this.legByeRuns = d.legByeRuns();
        this.legal = d.legal();
        this.wicket = d.wicket();
        this.dismissedId = b.dismissedId();
        this.scoreRuns = after.runs();
        this.scoreWickets = after.wickets();
        this.scoreLegalBalls = after.legalBalls();
        this.target = after.target();
        this.commentary = commentary;
        this.createdAt = Instant.now();
    }
}
