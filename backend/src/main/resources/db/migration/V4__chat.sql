CREATE TABLE chat_messages (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    match_id          VARCHAR(40)  NOT NULL REFERENCES matches,
    user_id           BIGINT       NOT NULL REFERENCES users,
    text              VARCHAR(280) NOT NULL,
    sentiment         VARCHAR(8)   NOT NULL CHECK (sentiment IN ('POSITIVE', 'NEUTRAL', 'NEGATIVE')),
    moderation_source VARCHAR(5)   NOT NULL CHECK (moderation_source IN ('AI', 'RULES')),
    created_at        TIMESTAMPTZ  NOT NULL
);
CREATE INDEX chat_recent ON chat_messages (match_id, id DESC);
