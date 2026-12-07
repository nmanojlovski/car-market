-- Photos and logos move out of the database into file storage: Cloudflare R2 in production, a folder locally
-- (see the README's "Photos and logos"). The rows keep only where each file is. V18 (CopyImagesToStorage.java)
-- copies the images already here over; V19 then drops the old columns.
ALTER TABLE car_photo
    ADD COLUMN storage_key   varchar(200),
    ADD COLUMN thumbnail_key varchar(200),
    ALTER COLUMN data DROP NOT NULL;

-- Each new logo gets a key of its own, which replaces logo_updated_at in the logo's address
ALTER TABLE customer ADD COLUMN logo_key varchar(200);
