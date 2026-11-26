BEGIN;

ALTER TABLE customer
    ADD COLUMN IF NOT EXISTS role VARCHAR(10);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND table_name = 'customer'
          AND column_name = 'role_id'
    ) AND to_regclass(current_schema() || '.role') IS NOT NULL THEN
        UPDATE customer c
        SET role = CASE
            WHEN upper(COALESCE(r.nama, 'USER')) = 'ADMIN' THEN 'ADMIN'
            ELSE 'USER'
        END
        FROM role r
        WHERE r.id = c.role_id;
    END IF;
END;
$$;

UPDATE customer SET role = 'USER' WHERE role IS NULL;

ALTER TABLE customer
    ALTER COLUMN role SET DEFAULT 'USER',
    ALTER COLUMN role SET NOT NULL;

ALTER TABLE customer
    DROP CONSTRAINT IF EXISTS customer_role_check;

ALTER TABLE customer
    ADD CONSTRAINT customer_role_check CHECK (role IN ('ADMIN', 'USER'));

ALTER TABLE customer
    DROP COLUMN IF EXISTS role_id;

DROP TABLE IF EXISTS role;

COMMIT;
