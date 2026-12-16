-- Users and per-device API tokens. Tokens are stored as SHA-256 hashes only.
CREATE TABLE app_user
(
    id            uuid        NOT NULL PRIMARY KEY,
    username      text        NOT NULL,
    password_hash text        NOT NULL,
    role          text        NOT NULL DEFAULT 'user' CHECK (role IN ('admin', 'user')),
    created_at    timestamptz NOT NULL DEFAULT NOW(),
    updated_at    timestamptz NOT NULL DEFAULT NOW(),
    deleted_at    timestamptz
);

CREATE UNIQUE INDEX app_user_username_key ON app_user (LOWER(username)) WHERE deleted_at IS NULL;

-- Personal table: carries owner_id. Revoking a token is a soft delete.
CREATE TABLE api_token
(
    id           uuid        NOT NULL PRIMARY KEY,
    owner_id     uuid        NOT NULL REFERENCES app_user (id),
    name         text        NOT NULL,
    token_hash   bytea       NOT NULL UNIQUE,
    last_used_at timestamptz,
    created_at   timestamptz NOT NULL DEFAULT NOW(),
    updated_at   timestamptz NOT NULL DEFAULT NOW(),
    deleted_at   timestamptz
);

CREATE INDEX api_token_owner_id_idx ON api_token (owner_id);
