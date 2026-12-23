package com.krikbuzz.innings;

import com.krikbuzz.scoreboard.rules.Delivery;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "bowling_cards")
public class BowlingCard {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "innings_id") private long inningsId;
    @Column(name = "player_id") private long playerId;
    @Column(name = "legal_balls") private int legalBalls;
    @Column(name = "runs_conceded") private int runsConceded;
    private int wickets;
    private int maidens;

    protected BowlingCard() {
    }

    BowlingCard(long inningsId, long playerId) {
        this.inningsId = inningsId;
        this.playerId = playerId;
    }

    void bowled(Delivery d, boolean maiden) {
        legalBalls += d.legal() ? 1 : 0;
        runsConceded += d.chargedToBowler();
        wickets += d.wicket() != null && d.wicket().creditedToBowler() ? 1 : 0;
        maidens += maiden ? 1 : 0;
    }

    public long playerId() { return playerId; }
    public int legalBalls() { return legalBalls; }
    public int runsConceded() { return runsConceded; }
    public int wickets() { return wickets; }
    public int maidens() { return maidens; }
}
