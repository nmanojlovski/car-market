-- A company's logo, shown next to its name (see the README's "Company logos"). Kept in its own table, so loading
-- a seller with every car doesn't load the image too. Deleting the seller profile deletes its logo.
CREATE TABLE customer_logo (
    customer_id  varchar(36) PRIMARY KEY REFERENCES customer (id) ON DELETE CASCADE,
    content_type varchar(30) NOT NULL,
    data         bytea       NOT NULL
);

-- When the logo last changed, or null without one. Its address carries this, so browsers can keep it cached.
ALTER TABLE customer
    ADD COLUMN logo_updated_at timestamp;
