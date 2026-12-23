package com.krikbuzz.match;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "players")
class Player {
    @Id private Long id;
    @Column(name = "team_id") private long teamId;
    private String name;
    @Column(name = "batting_order") private int battingOrder;
    private boolean bowls;

    protected Player() {
    }

    Long id() { return id; }
    String name() { return name; }
    boolean bowls() { return bowls; }
}
