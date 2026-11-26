BEGIN;

ALTER TABLE transaksi
    ADD COLUMN IF NOT EXISTS nama_bank_tujuan VARCHAR(100);

UPDATE transaksi
SET nama_bank_tujuan = 'Tidak Ditentukan'
WHERE nama_bank_tujuan IS NULL;

ALTER TABLE transaksi
    ALTER COLUMN nama_bank_tujuan SET NOT NULL;

COMMIT;
