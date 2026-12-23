package com.krikbuzz.match;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "teams")
class Team {
    @Id private Long id;
    private String code;
    private String name;
    @Column(name = "logo_key") private String logoKey;

    protected Team() {
    }

    TeamView toView() {
        return new TeamView(id, code, name, logoKey);
    }
}
