-- An optional spot on the map for a seller profile (see the README's "Seller location" section).
-- Both are set or both are empty; the API refuses one without the other. Existing sellers have none.
ALTER TABLE customer ADD COLUMN latitude double precision;
ALTER TABLE customer ADD COLUMN longitude double precision;
ALTER TABLE customer ADD CONSTRAINT customer_location_check CHECK (
    (latitude IS NULL AND longitude IS NULL)
    OR (latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180));
