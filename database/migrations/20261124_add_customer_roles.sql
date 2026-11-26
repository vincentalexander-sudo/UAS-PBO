BEGIN;

ALTER TABLE customer
    ADD COLUMN IF NOT EXISTS role VARCHAR(10) NOT NULL DEFAULT 'USER';

ALTER TABLE customer
    DROP CONSTRAINT IF EXISTS customer_role_check;

ALTER TABLE customer
    ADD CONSTRAINT customer_role_check CHECK (role IN ('ADMIN', 'USER'));

COMMIT;
