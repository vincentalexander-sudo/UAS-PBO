BEGIN;

ALTER TABLE transaksi
    ALTER COLUMN penerima_id DROP NOT NULL;

ALTER TABLE transaksi
    ADD COLUMN IF NOT EXISTS penerima_no_rekening VARCHAR(30);

UPDATE transaksi t
SET penerima_no_rekening = r.no_rekening
FROM rekening r
WHERE t.penerima_id = r.id
  AND t.penerima_no_rekening IS NULL;

ALTER TABLE transaksi
    ALTER COLUMN penerima_no_rekening SET NOT NULL;

COMMIT;
