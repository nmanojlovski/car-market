-- Set by admins (see the README's "Highlighted and sponsored listings"): a highlighted car's card is orange, and
-- a sponsored car is moved up in the search and marked as sponsored. Every existing car is neither.
-- IF NOT EXISTS: a database that ran this branch before the migration was renumbered (it was V11)
-- has these already, and only needs its record of having run it moved.
ALTER TABLE car
    ADD COLUMN IF NOT EXISTS highlighted boolean NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS sponsored   boolean NOT NULL DEFAULT false;
