-- Staying logged in on the web page (see the README's "Staying logged in"). Logging in gives the browser a random
-- token in a cookie; only its SHA-256 hash is kept here, so a copy of the database can't be used to log in.
-- Numbered after the image migrations (V17 to V19), which are meant to reach master first.
CREATE TABLE login_token (
    id           varchar(36) PRIMARY KEY,
    account_id   varchar(36) NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    token_hash   varchar(64) NOT NULL UNIQUE,
    remember     boolean     NOT NULL,
    created_at   timestamp   NOT NULL,
    last_used_at timestamp   NOT NULL,
    expires_at   timestamp   NOT NULL
);

CREATE INDEX idx_login_token_account ON login_token (account_id);
CREATE INDEX idx_login_token_expires ON login_token (expires_at);
