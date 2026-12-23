package com.krikbuzz.ai;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "innings_summaries")
class Summary {
    @Id @Column(name = "innings_id") private Long inningsId;
    @Column(name = "match_id") private String matchId;
    private int cycle;
    private int number;
    private String content;
    private String source;

    protected Summary() {
    }

    Summary(long inningsId, String matchId, int cycle, int number, String content, String source) {
        this.inningsId = inningsId;
        this.matchId = matchId;
        this.cycle = cycle;
        this.number = number;
        this.content = content;
        this.source = source;
    }

    int cycle() { return cycle; }
    int number() { return number; }
    String content() { return content; }
    String source() { return source; }
}
