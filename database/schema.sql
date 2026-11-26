-- Skema database Sistem Perbankan (JavaFX + PostgreSQL)
-- Pewarisan class diagram dipetakan dengan strategi JOINED TABLE (TM12):
--   Person  <- Customer                          => person  + customer
--   Rekening <- RekeningBank / VirtualAccount    => rekening + rekening_bank + virtual_account
-- Association (TM13): rekening -> customer (pemilik), transaksi -> rekening (pengirim & penerima).
--
-- Langkah:
--   1. Buat database:   CREATE DATABASE bank_db;
--   2. Jalankan file ini:  psql -U postgres -d bank_db -f database/schema.sql

DROP TABLE IF EXISTS transaksi;
DROP TABLE IF EXISTS rekening_bank;
DROP TABLE IF EXISTS virtual_account;
DROP TABLE IF EXISTS rekening;
DROP TABLE IF EXISTS customer;
DROP TABLE IF EXISTS person;

-- ===== Parent: Person =====
CREATE TABLE person (
    id      SERIAL PRIMARY KEY,
    kode    VARCHAR(30)  NOT NULL,
    nama    VARCHAR(100) NOT NULL,
    no_hp   VARCHAR(20)  NOT NULL,
    alamat  VARCHAR(200) NOT NULL
);

-- ===== Child: Customer (customer_id = person.id) =====
CREATE TABLE customer (
    customer_id  INTEGER PRIMARY KEY,
    username     VARCHAR(50)  NOT NULL UNIQUE,
    password     VARCHAR(64)  NOT NULL,
    role         VARCHAR(10)  NOT NULL DEFAULT 'USER' CHECK (role IN ('ADMIN', 'USER')),
    CONSTRAINT fk_person_id FOREIGN KEY (customer_id)
        REFERENCES person(id) ON DELETE CASCADE
);

-- ===== Parent: Rekening =====
-- Kolom jenis = discriminator, dipakai DAO untuk memilih child yang di-join.
-- customer_id = association ke pemilik rekening.
CREATE TABLE rekening (
    id           SERIAL PRIMARY KEY,
    jenis        VARCHAR(20)   NOT NULL CHECK (jenis IN ('Rekening Bank', 'Virtual Account')),
    no_rekening  VARCHAR(30)   NOT NULL UNIQUE,
    customer_id  INTEGER       NOT NULL REFERENCES customer(customer_id),
    saldo        NUMERIC(18,2) NOT NULL DEFAULT 0 CHECK (saldo >= 0),
    mata_uang    VARCHAR(10)   NOT NULL
);

-- ===== Child: RekeningBank =====
CREATE TABLE rekening_bank (
    rekening_id  INTEGER PRIMARY KEY,
    nama_bank    VARCHAR(100) NOT NULL,
    cabang       VARCHAR(100) NOT NULL,
    CONSTRAINT fk_rekening_bank FOREIGN KEY (rekening_id)
        REFERENCES rekening(id) ON DELETE CASCADE
);

-- ===== Child: VirtualAccount =====
CREATE TABLE virtual_account (
    rekening_id    INTEGER PRIMARY KEY,
    kode_company   VARCHAR(30)  NOT NULL,
    merchant_name  VARCHAR(100) NOT NULL,
    CONSTRAINT fk_virtual_account FOREIGN KEY (rekening_id)
        REFERENCES rekening(id) ON DELETE CASCADE
);

-- ===== Transaksi (pengirim lokal; penerima lokal opsional atau nomor eksternal) =====
CREATE TABLE transaksi (
    id               SERIAL PRIMARY KEY,
    no_referensi     VARCHAR(30)   NOT NULL UNIQUE,
    tanggal_waktu    VARCHAR(30)   NOT NULL,
    status           VARCHAR(50)   NOT NULL DEFAULT 'pending',
    jenis_transaksi  VARCHAR(100)  NOT NULL,
    nominal          NUMERIC(18,2) NOT NULL CHECK (nominal > 0),
    berita           VARCHAR(200),
    pengirim_id          INTEGER       NOT NULL REFERENCES rekening(id),
    penerima_id          INTEGER       REFERENCES rekening(id),
    penerima_no_rekening VARCHAR(30)   NOT NULL,
    penerima_nama        VARCHAR(100)  NOT NULL,
    nama_bank_tujuan     VARCHAR(100)  NOT NULL,
    mata_uang            VARCHAR(10)   NOT NULL,
    CHECK (penerima_id IS NULL OR pengirim_id <> penerima_id)
);

-- ===== Data awal (login: budis / Budi@1234, fincode / Fin@1234) =====
-- Password awal disimpan sebagai hash BCrypt.
INSERT INTO person (kode, nama, no_hp, alamat) VALUES
    ('CA-01', 'BUDI SONTOSO',      '092828382',  'jl sudirman'),
    ('CA-01', 'Vincent Alexander', '082929328',  'jl sudirman');
INSERT INTO customer (customer_id, username, password, role) VALUES
    (1, 'budis',   '$2a$10$ZzN8j1qs4FTog4XwdNq5uOphZEzMhuoFEbVE4KPTBVpeZn7Ng9MSe', 'ADMIN'),
    (2, 'fincode', '$2a$10$MDIJ30i6evQX4Q/fhK3iv.ovjVG7IjaC2HpNw910MRjsE249nOT9S', 'USER');

INSERT INTO rekening (jenis, no_rekening, customer_id, saldo, mata_uang) VALUES
    ('Rekening Bank',   '0987654321',   1, 1500000, 'IDR'),
    ('Rekening Bank',   '1234567890',   2, 2000000, 'IDR'),
    ('Virtual Account', '262626919232', 1,  500000, 'IDR');
INSERT INTO rekening_bank (rekening_id, nama_bank, cabang) VALUES
    (1, 'Nexabank', 'Jakarta Pusat'),
    (2, 'Nexabank', 'Tangerang');
INSERT INTO virtual_account (rekening_id, kode_company, merchant_name) VALUES
    (3, 'VA-001', 'GOPAY');
