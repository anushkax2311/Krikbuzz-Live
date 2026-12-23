package com.krikbuzz.innings;

import com.krikbuzz.scoreboard.rules.Delivery;
import com.krikbuzz.scoreboard.rules.Wicket;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "batting_cards")
public class BattingCard {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "innings_id") private long inningsId;
    @Column(name = "player_id") private long playerId;
    private int runs;
    private int balls;
    private int fours;
    private int sixes;
    @Enumerated(EnumType.STRING) private Wicket dismissal;

    protected BattingCard() {
    }

    BattingCard(long inningsId, long playerId) {
        this.inningsId = inningsId;
        this.playerId = playerId;
    }

    void faced(Delivery d, boolean out) {
        runs += d.batRuns();
        // A wide is not a ball faced; a no-ball is.
        balls += d.wideRuns() == 0 ? 1 : 0;
        fours += d.batRuns() == 4 ? 1 : 0;
        sixes += d.batRuns() == 6 ? 1 : 0;
        if (out) {
            dismissal = d.wicket();
        }
    }

    public long playerId() { return playerId; }
    public int runs() { return runs; }
    public int balls() { return balls; }
    public int fours() { return fours; }
    public int sixes() { return sixes; }
    public Wicket dismissal() { return dismissal; }
}
