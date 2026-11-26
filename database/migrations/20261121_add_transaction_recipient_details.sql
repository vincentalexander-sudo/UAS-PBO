BEGIN;

ALTER TABLE transaksi
    ADD COLUMN IF NOT EXISTS penerima_nama VARCHAR(100);

ALTER TABLE transaksi
    ADD COLUMN IF NOT EXISTS mata_uang VARCHAR(10);

UPDATE transaksi t
SET penerima_nama = COALESCE((
    SELECT p.nama
    FROM rekening tujuan
    JOIN customer c ON c.customer_id = tujuan.customer_id
    JOIN person p ON p.id = c.customer_id
    WHERE tujuan.id = t.penerima_id
), 'Penerima Eksternal')
WHERE t.penerima_nama IS NULL;

UPDATE transaksi t
SET mata_uang = pengirim.mata_uang
FROM rekening pengirim
WHERE pengirim.id = t.pengirim_id
  AND t.mata_uang IS NULL;

ALTER TABLE transaksi
    ALTER COLUMN penerima_nama SET NOT NULL;

ALTER TABLE transaksi
    ALTER COLUMN mata_uang SET NOT NULL;

COMMIT;
