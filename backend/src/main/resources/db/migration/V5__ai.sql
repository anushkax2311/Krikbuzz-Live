CREATE TABLE commentary (
    ball_id  BIGINT PRIMARY KEY REFERENCES balls ON DELETE CASCADE,
    match_id VARCHAR(40)  NOT NULL,
    seq      BIGINT       NOT NULL,
    text     VARCHAR(240) NOT NULL,
    UNIQUE (match_id, seq)
);
CREATE TABLE innings_summaries (
    innings_id BIGINT PRIMARY KEY REFERENCES innings ON DELETE CASCADE,
    match_id   VARCHAR(40) NOT NULL,
    cycle      INTEGER     NOT NULL,
    number     INTEGER     NOT NULL,
    content    TEXT        NOT NULL,
    source     VARCHAR(8)  NOT NULL CHECK (source IN ('AI', 'TEMPLATE'))
);
