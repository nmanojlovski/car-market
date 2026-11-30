-- Deletes made before these foreign keys existed could leave rows pointing at a customer
-- that is gone. Remove or unlink them first, otherwise the constraints below cannot be added.
DELETE FROM car
WHERE customer_id NOT IN (SELECT id FROM customer);

UPDATE account
SET customer_id = NULL
WHERE customer_id IS NOT NULL
  AND customer_id NOT IN (SELECT id FROM customer);

-- Deleting a customer deletes its cars and unlinks its account
ALTER TABLE car
    ADD CONSTRAINT fk_car_customer FOREIGN KEY (customer_id) REFERENCES customer (id) ON DELETE CASCADE;

CREATE INDEX idx_car_customer_id ON car (customer_id);

ALTER TABLE account
    ADD CONSTRAINT fk_account_customer FOREIGN KEY (customer_id) REFERENCES customer (id) ON DELETE SET NULL,
    ADD CONSTRAINT unique_account_customer UNIQUE (customer_id);

-- float(10) is a 4-byte real (about 7 significant digits), which loses the cents on larger prices
ALTER TABLE car
    ALTER COLUMN price TYPE numeric(12, 2);

-- Address and phone are optional in the API, so leaving them out failed with a 500
ALTER TABLE customer
    ALTER COLUMN address DROP NOT NULL,
    ALTER COLUMN phone DROP NOT NULL;

-- Never used: a customer's cars are found through car.customer_id
ALTER TABLE customer
    DROP COLUMN cars;
