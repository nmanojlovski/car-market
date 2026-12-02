-- Admins and blocked accounts (see the README's "Admin" section). Every existing account stays a normal,
-- unblocked user; the first admin is made by hand with an UPDATE.
ALTER TABLE account
    ADD COLUMN role    varchar(10) NOT NULL DEFAULT 'USER',
    ADD COLUMN blocked boolean     NOT NULL DEFAULT false;

-- So a typo in that hand-written UPDATE (say 'admin') fails instead of leaving an account no one can log in to
ALTER TABLE account
    ADD CONSTRAINT account_role_check CHECK (role IN ('USER', 'ADMIN'));
