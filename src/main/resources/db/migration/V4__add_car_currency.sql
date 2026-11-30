-- Prices can now be in euro (EUR) or Macedonian denar (MKD).
-- Cars listed before this had no currency; treat them as euro.
ALTER TABLE car
    ADD COLUMN currency varchar(3) NOT NULL DEFAULT 'EUR';

-- From now on the app always sets the currency itself
ALTER TABLE car
    ALTER COLUMN currency DROP DEFAULT;
