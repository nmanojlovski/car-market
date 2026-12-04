-- Set by admins (see the README's "Highlighted and sponsored listings"): a highlighted car's card is orange, and
-- a sponsored car is moved up in the search and marked as sponsored. Every existing car is neither.
ALTER TABLE car
    ADD COLUMN highlighted boolean NOT NULL DEFAULT false,
    ADD COLUMN sponsored   boolean NOT NULL DEFAULT false;
