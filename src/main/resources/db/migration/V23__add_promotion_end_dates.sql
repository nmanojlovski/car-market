-- Sellers can turn on the orange card and the sponsored placing for their own listings, for 30 days each (see the
-- README's "Promoting a listing"). When each ends; empty while it is off, or when an admin turned it on for good.
ALTER TABLE car ADD COLUMN highlighted_until timestamp;
ALTER TABLE car ADD COLUMN sponsored_until timestamp;
