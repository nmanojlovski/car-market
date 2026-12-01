-- The municipality where the car is being sold. The API requires it for every new or edited listing;
-- cars listed before this have none until their seller edits them.
ALTER TABLE car
    ADD COLUMN municipality varchar(30);

CREATE INDEX idx_car_municipality ON car (municipality);
