CREATE TABLE users (
    id            UUID         PRIMARY KEY,
    email         VARCHAR(320) NOT NULL,
    password_hash VARCHAR(100) NOT NULL
);

CREATE UNIQUE INDEX ux_users_email ON users (email);

CREATE TABLE processing_log (
    id          UUID        PRIMARY KEY,
    user_id     UUID        NOT NULL REFERENCES users (id),
    input_text  TEXT        NOT NULL,
    output_text TEXT        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL
);

CREATE INDEX ix_processing_log_user_created ON processing_log (user_id, created_at DESC);
