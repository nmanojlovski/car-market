-- When someone signed up and agreed to the Terms of Use and the Privacy Policy, and which version of them.
-- Accounts made before the terms existed have neither.
ALTER TABLE account ADD COLUMN terms_accepted_at timestamp;
ALTER TABLE account ADD COLUMN terms_version varchar(20);
