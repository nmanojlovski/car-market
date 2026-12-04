-- A small JPEG copy of each photo, for the car lists (see the README's "Photo sizes" section). NULL: not made
-- yet, so it is made the first time it is asked for. An empty value: the photo is small already (or can't be
-- read), so the photo itself is used.
ALTER TABLE car_photo ADD COLUMN thumbnail bytea;
