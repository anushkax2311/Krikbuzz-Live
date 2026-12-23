CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    name          VARCHAR(60)  NOT NULL,
    role          VARCHAR(10)  NOT NULL CHECK (role IN ('FAN', 'ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Case-insensitive uniqueness. This index, not application code, is what stops duplicates under concurrency.
CREATE UNIQUE INDEX users_email_unique ON users (lower(email));
