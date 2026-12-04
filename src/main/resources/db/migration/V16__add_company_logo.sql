-- A company's logo, shown next to its name (see the README's "Company logos"). Kept in its own table, so loading
-- a seller with every car doesn't load the image too. Deleting the seller profile deletes its logo.
-- IF NOT EXISTS: a database that ran this branch before the migration was renumbered (it was V12)
-- has these already, and only needs its record of having run it moved.
CREATE TABLE IF NOT EXISTS customer_logo (
    customer_id  varchar(36) PRIMARY KEY REFERENCES customer (id) ON DELETE CASCADE,
    content_type varchar(30) NOT NULL,
    data         bytea       NOT NULL
);

-- When the logo last changed, or null without one. Its address carries this, so browsers can keep it cached.
ALTER TABLE customer
    ADD COLUMN IF NOT EXISTS logo_updated_at timestamp;
