# Hubungan Antar Tabel (database `bank_db`)

Database baru khusus proyek GUI (bukan database latihan perkuliahan).

| Tabel anak (FK) | Kolom FK | Tabel induk | Kolom PK | Jenis hubungan | ON DELETE |
|---|---|---|---|---|---|
| customer | customer_id | person | id | Inheritance (joined table), 1 : 1 | CASCADE |
| rekening | customer_id | customer | customer_id | Association, N : 1 (pemilik) | restrict |
| rekening_bank | rekening_id | rekening | id | Inheritance (joined table), 1 : 1 | CASCADE |
| virtual_account | rekening_id | rekening | id | Inheritance (joined table), 1 : 1 | CASCADE |
| transaksi | pengirim_id | rekening | id | Association, N : 1 (pengirim) | restrict |
| transaksi | penerima_id (opsional) | rekening | id | Association, N : 1 (penerima lokal) | restrict |

```mermaid
graph LR
  customer -->|customer_id = id| person
  rekening -->|customer_id| customer
  rekening_bank -->|rekening_id = id| rekening
  virtual_account -->|rekening_id = id| rekening
  transaksi -->|pengirim_id| rekening
  transaksi -->|penerima_id, opsional| rekening
```

![Diagram hubungan antar tabel](hubungan_tabel.svg)

Jika penerima berada di luar sistem, `penerima_id` bernilai `NULL` dan nomor tujuan
disimpan di `transaksi.penerima_no_rekening` tanpa foreign key ke tabel `rekening`.

Diagram gambar di atas mencakup keenam tabel dan relasi foreign key-nya; diagram ini
menampilkan hubungan antar tabel, bukan ERD.
