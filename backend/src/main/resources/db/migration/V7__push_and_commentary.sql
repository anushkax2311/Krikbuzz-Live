-- AI commentary lines may be longer than the template lines.
ALTER TABLE balls ALTER COLUMN template_text TYPE VARCHAR(240);

CREATE TABLE push_subscriptions (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    endpoint   VARCHAR(600)  NOT NULL UNIQUE,
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- One key pair for the whole deployment, generated on first start.
CREATE TABLE vapid_keys (
    id          SMALLINT PRIMARY KEY CHECK (id = 1),
    public_key  VARCHAR(200) NOT NULL,
    private_key VARCHAR(400) NOT NULL
);
