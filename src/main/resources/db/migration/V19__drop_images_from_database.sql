-- The images are in file storage now (V18). Every photo must have its file by here: SET NOT NULL stops the
-- migration if one doesn't, rather than leave a photo nobody can see.
ALTER TABLE car_photo
    DROP COLUMN data,
    DROP COLUMN thumbnail,
    ALTER COLUMN storage_key SET NOT NULL;

DROP TABLE customer_logo;
ALTER TABLE customer DROP COLUMN logo_updated_at;
