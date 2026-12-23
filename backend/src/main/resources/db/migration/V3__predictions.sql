CREATE TABLE predictions (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users,
    match_id   VARCHAR(40) NOT NULL REFERENCES matches,
    cycle      INTEGER     NOT NULL,
    innings_no INTEGER     NOT NULL CHECK (innings_no IN (1, 2)),
    over_no    INTEGER     NOT NULL CHECK (over_no BETWEEN 1 AND 20),
    bucket     VARCHAR(6)  NOT NULL CHECK (bucket IN ('LOW', 'MEDIUM', 'HIGH')),
    status     VARCHAR(6)  NOT NULL CHECK (status IN ('OPEN', 'SCORED', 'VOID')),
    points     INTEGER     NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    UNIQUE (user_id, match_id, cycle, innings_no, over_no)
);
CREATE INDEX predictions_settlement ON predictions (match_id, cycle, innings_no, over_no) WHERE status = 'OPEN';
