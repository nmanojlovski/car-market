-- Cars a logged-in user has saved to look at later (see the README's "Favorites" section). A saved car goes
-- away with the car, and all of a user's saved cars go away with their account.
CREATE TABLE favorite (
    id         varchar(36) PRIMARY KEY,
    account_id varchar(36) NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    car_id     varchar(36) NOT NULL REFERENCES car (id) ON DELETE CASCADE,
    created_at timestamp   NOT NULL,
    CONSTRAINT favorite_account_car_unique UNIQUE (account_id, car_id)
);

-- The list of one user's saved cars, newest first
CREATE INDEX favorite_account_created_idx ON favorite (account_id, created_at DESC);
-- Deleting a car looks for its saved copies
CREATE INDEX favorite_car_idx ON favorite (car_id);
