-- The details buyers filter by. Cars listed before this have none, so the columns allow empty values;
-- the API requires mileage, fuel type and transmission for every new or edited listing.
ALTER TABLE car
    ADD COLUMN mileage      integer,
    ADD COLUMN fuel_type    varchar(20),
    ADD COLUMN transmission varchar(20),
    ADD COLUMN engine_size  integer,
    ADD COLUMN power        integer,
    ADD COLUMN description  varchar(2000);

-- Photos of a car, stored in the database. Deleting a car deletes its photos.
CREATE TABLE car_photo (
    id           varchar(36) PRIMARY KEY,
    car_id       varchar(36) NOT NULL REFERENCES car (id) ON DELETE CASCADE,
    content_type varchar(30) NOT NULL,
    data         bytea       NOT NULL,
    sort_order   integer     NOT NULL,
    created_at   timestamp   NOT NULL,
    updated_at   timestamp   NOT NULL
);

CREATE INDEX idx_car_photo_car ON car_photo (car_id, sort_order);
