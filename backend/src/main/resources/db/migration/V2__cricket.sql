CREATE TABLE teams (
    id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code     VARCHAR(3)  NOT NULL UNIQUE,
    name     VARCHAR(60) NOT NULL,
    logo_key VARCHAR(40) NOT NULL
);

CREATE TABLE players (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    team_id       BIGINT      NOT NULL REFERENCES teams,
    name          VARCHAR(60) NOT NULL,
    batting_order INTEGER     NOT NULL,
    bowls         BOOLEAN     NOT NULL,
    UNIQUE (team_id, batting_order)
);

-- One row per match. This row is the lock that serialises ball writes.
CREATE TABLE matches (
    id              VARCHAR(40) PRIMARY KEY,
    home_team_id    BIGINT      NOT NULL REFERENCES teams,
    away_team_id    BIGINT      NOT NULL REFERENCES teams,
    status          VARCHAR(12) NOT NULL,
    cycle           INTEGER     NOT NULL,
    current_innings INTEGER     NOT NULL,
    last_seq        BIGINT      NOT NULL,
    next_ball_at    TIMESTAMPTZ NOT NULL,
    sim_seed        BIGINT      NOT NULL
);

CREATE TABLE innings (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    match_id        VARCHAR(40) NOT NULL REFERENCES matches,
    cycle           INTEGER     NOT NULL,
    number          INTEGER     NOT NULL,
    batting_team_id BIGINT      NOT NULL REFERENCES teams,
    bowling_team_id BIGINT      NOT NULL REFERENCES teams,
    runs            INTEGER     NOT NULL,
    wickets         INTEGER     NOT NULL,
    legal_balls     INTEGER     NOT NULL,
    target          INTEGER,
    striker_id      BIGINT      NOT NULL REFERENCES players,
    non_striker_id  BIGINT      NOT NULL REFERENCES players,
    bowler_id       BIGINT      NOT NULL REFERENCES players,
    free_hit        BOOLEAN     NOT NULL,
    over_conceded   INTEGER     NOT NULL,
    completed_at    TIMESTAMPTZ,
    UNIQUE (match_id, cycle, number)
);

CREATE TABLE batting_cards (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    innings_id BIGINT  NOT NULL REFERENCES innings ON DELETE CASCADE,
    player_id  BIGINT  NOT NULL REFERENCES players,
    runs       INTEGER NOT NULL,
    balls      INTEGER NOT NULL,
    fours      INTEGER NOT NULL,
    sixes      INTEGER NOT NULL,
    dismissal  VARCHAR(10),
    UNIQUE (innings_id, player_id)
);

CREATE TABLE bowling_cards (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    innings_id    BIGINT  NOT NULL REFERENCES innings ON DELETE CASCADE,
    player_id     BIGINT  NOT NULL REFERENCES players,
    legal_balls   INTEGER NOT NULL,
    runs_conceded INTEGER NOT NULL,
    wickets       INTEGER NOT NULL,
    maidens       INTEGER NOT NULL,
    UNIQUE (innings_id, player_id)
);

CREATE TABLE balls (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    match_id          VARCHAR(40)  NOT NULL REFERENCES matches,
    innings_id        BIGINT       NOT NULL REFERENCES innings ON DELETE CASCADE,
    cycle             INTEGER      NOT NULL,
    innings_no        INTEGER      NOT NULL,
    seq               BIGINT       NOT NULL,
    over_no           INTEGER      NOT NULL,
    ball_in_over      INTEGER      NOT NULL,
    striker_id        BIGINT       NOT NULL REFERENCES players,
    non_striker_id    BIGINT       NOT NULL REFERENCES players,
    bowler_id         BIGINT       NOT NULL REFERENCES players,
    bat_runs          INTEGER      NOT NULL,
    wide_runs         INTEGER      NOT NULL,
    noball_runs       INTEGER      NOT NULL,
    bye_runs          INTEGER      NOT NULL,
    legbye_runs       INTEGER      NOT NULL,
    is_legal          BOOLEAN      NOT NULL,
    wicket_type       VARCHAR(10),
    dismissed_id      BIGINT REFERENCES players,
    score_runs        INTEGER      NOT NULL,
    score_wickets     INTEGER      NOT NULL,
    score_legal_balls INTEGER      NOT NULL,
    target            INTEGER,
    template_text     VARCHAR(200) NOT NULL,
    created_at        TIMESTAMPTZ  NOT NULL,
    UNIQUE (match_id, seq)
);
CREATE INDEX balls_innings_over ON balls (innings_id, over_no);

-- Fictional teams and players.
INSERT INTO teams (code, name, logo_key) VALUES
    ('LCL', 'Lime City Lions', 'lion'),
    ('HBH', 'Harbour Hawks', 'hawk');

INSERT INTO players (team_id, name, batting_order, bowls)
SELECT t.id, p.name, p.ord, p.ord >= 6
FROM teams t
JOIN (VALUES
    ('LCL','Arin Vale',1),('LCL','Dev Maren',2),('LCL','Kabir Sol',3),('LCL','Neel Oran',4),
    ('LCL','Ishan Reve',5),('LCL','Rudra Kesh',6),('LCL','Tanay Brook',7),('LCL','Veer Ashby',8),
    ('LCL','Om Larkin',9),('LCL','Zayan Pike',10),('LCL','Yash Corin',11),
    ('HBH','Milan Drew',1),('HBH','Aarav Quill',2),('HBH','Reyan Holt',3),('HBH','Sahil Merritt',4),
    ('HBH','Ekan Rowe',5),('HBH','Parth Nilsen',6),('HBH','Laksh Ford',7),('HBH','Uday Sterne',8),
    ('HBH','Nirav Cole',9),('HBH','Harit Wren',10),('HBH','Jai Calder',11)
) AS p(code, name, ord) ON p.code = t.code;

INSERT INTO matches (id, home_team_id, away_team_id, status, cycle, current_innings, last_seq, next_ball_at, sim_seed)
SELECT 'demo', h.id, a.id, 'LIVE', 1, 1, 0, now(), 20261222
FROM teams h, teams a WHERE h.code = 'LCL' AND a.code = 'HBH';
