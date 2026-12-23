CREATE TABLE reactions (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    match_id   VARCHAR(40) NOT NULL REFERENCES matches,
    user_id    BIGINT      NOT NULL REFERENCES users,
    type       VARCHAR(10) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX reactions_recent ON reactions (match_id, created_at DESC);
