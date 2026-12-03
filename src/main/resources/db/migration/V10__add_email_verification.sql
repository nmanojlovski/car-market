-- Confirming the email and choosing a new password by email (see the README's "Email" section)

-- False until the owner opens the link sent to their email. Accounts made before this were never asked to
-- confirm theirs, so they count as confirmed and keep working as they did.
ALTER TABLE account ADD COLUMN email_verified boolean NOT NULL DEFAULT false;
UPDATE account SET email_verified = true;

-- Room for any valid address (at most 254 characters), kept in lower case, so Ana@Gmail.com and ana@gmail.com
-- are one account. Sign-up has refused the same email in other letters for a while; an old account whose email
-- would still clash with another's in lower case keeps its spelling instead of failing this migration.
ALTER TABLE account ALTER COLUMN email TYPE varchar(254);
UPDATE account a SET email = lower(a.email)
WHERE a.email <> lower(a.email)
  AND NOT EXISTS (SELECT 1 FROM account b WHERE b.id <> a.id AND lower(b.email) = lower(a.email));

-- The links sent by email. Only a SHA-256 hash of each link's token is kept, so someone reading the database
-- can't use the links. Used and expired rows stay for 7 days, because they count towards the 5 emails a day.
CREATE TABLE email_token (
    id         varchar(36) PRIMARY KEY,
    account_id varchar(36) NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    purpose    varchar(20) NOT NULL,
    token_hash varchar(64) NOT NULL UNIQUE,
    expires_at timestamp   NOT NULL,
    used_at    timestamp,
    created_at timestamp   NOT NULL,
    CONSTRAINT email_token_purpose_check CHECK (purpose IN ('VERIFY_EMAIL', 'RESET_PASSWORD'))
);

CREATE INDEX idx_email_token_account ON email_token (account_id, purpose, created_at);
