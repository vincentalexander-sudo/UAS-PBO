# Sistem Perbankan (JavaFX + PostgreSQL)

Disesuaikan dengan materi **TM12 (Inheritance di Database + JavaFX)** dan **TM13 (Abstract, Interface, Association)**.

## Cara menjalankan
1. **Database** – buat database lalu jalankan skema (sudah berisi data awal):
   `CREATE DATABASE bank_db;` kemudian `psql -U postgres -d bank_db -f database/schema.sql`
   Untuk database yang sudah ada, jalankan sekali:
   `psql -U postgres -d bank_db -f database/migrations/20261121_allow_external_transaction_recipients.sql`
   Jalankan juga migrasi detail mata uang dan nama penerima:
   `psql -U postgres -d bank_db -f database/migrations/20261121_add_transaction_recipient_details.sql`
   Jalankan migrasi nama bank tujuan:
   `psql -U postgres -d bank_db -f database/migrations/20261121_add_destination_bank.sql`
   Untuk database lama yang belum memiliki kolom role, jalankan migrasi role akun:
   `psql -U postgres -d bank_db -f database/migrations/20261124_add_customer_roles.sql`
   Jika database sudah memakai tabel `role`, jalankan migrasi pengembalian enum:
   `psql -U postgres -d bank_db -f database/migrations/20261124_revert_role_table.sql`
   Jangan jalankan ulang `schema.sql` pada database berisi data karena skema tersebut menghapus tabel lama.
2. **Koneksi** – sesuaikan `URL`, `USER`, `PASSWORD` di `src/com/bank/database/PostgreSQLConnection.java`.
3. **Run** – dari VS Code (F5, konfigurasi "App (JavaFX)") atau `run.bat`.
   Lokasi JavaFX SDK diset ke `C:\javafx-sdk\javafx-sdk-26\lib`; ubah di `.vscode/*.json` dan `run.bat` bila berbeda.
4. **Login** dengan akun awal: `budis` / `Budi@1234` (ADMIN pada database baru) atau `fincode` / `Fin@1234` (USER).

## Role akun
- **ADMIN** mengelola customer, rekening, dan melihat seluruh riwayat transaksi.
- **USER** memakai fitur transfer dan hanya melihat transaksi yang melibatkan rekening miliknya. Registrasi publik selalu membuat akun USER.
- Pada database baru, akun demo `budis` disiapkan sebagai ADMIN. Ganti password demo sebelum dipakai sungguhan.
- Pada database lama, migrasi mempertahankan role ADMIN/USER yang tersimpan di kolom lama. Untuk mengubah role akun secara manual, gunakan:
  `UPDATE customer SET role = 'ADMIN' WHERE username = 'username_tepercaya';`
  Migrasi lama `20261124_add_customer_roles.sql` menetapkan akun lama sebagai USER; jalankan promosi jika diperlukan.
  Jangan promosikan akun demo dengan password yang belum diganti.
- Role disimpan sebagai nilai `ADMIN` atau `USER` pada `customer.role`; `Role` adalah enum tetap tanpa tabel, DAO, controller, atau menu tersendiri.

Driver JDBC (`lib/postgresql-42.7.2.jar`) dan library BCrypt (`lib/jbcrypt-0.4.jar`)
sudah disertakan. Password baru disimpan dalam bentuk hash BCrypt. Password lama dalam
database tetap dapat digunakan dan akan di-hash setelah login berhasil.

Nomor rekening tujuan eksternal dapat dicatat tanpa harus terdaftar di database.
Transfer ini mendebit rekening pengirim dan menyimpan riwayat, tetapi tidak dapat
mengirim dana atau memperbarui saldo di bank luar tanpa integrasi API bank. Nama
penerima dicatat bersama nomor rekening tujuan, dan mata uang transaksi harus sama
dengan mata uang rekening pengirim.

## Struktur
- `com.bank.model`      : Person (abstract), Login (interface), Customer, Role (enum), Rekening (abstract), RekeningBank, VirtualAccount, Transaksi
- `com.bank.database`   : PostgreSQLConnection, PersonDAO, CustomerDAO, RekeningDAO (parent), RekeningBankDAO, VirtualAccountDAO, TransaksiDAO
- `com.bank.controller` : LoginController, DashboardController, PersonTableController, CustomerTableController, RekeningMenuController, RekeningTableController, RekeningBankTableController, VirtualAccountTableController, TransaksiTableController, StrukDialog
- `com.bank.view`       : file FXML (login_form, main_window, person/customer/rekening/rekening_bank/virtual_account/transaksi _table, rekening_menu) dan `style.css`
- `com.bank.Main`       : mengatur perpindahan Login <-> Dashboard; `App.java` = entry point

## Kesesuaian class diagram PBO

| Class diagram | Implementasi project | Keterangan |
|---|---|---|
| `Person` | `model/Person.java` | Abstract class; menjadi parent `Customer`. |
| `Login` | `model/Login.java` | Interface; diimplementasikan `Customer`. |
| `Customer` | `model/Customer.java` | Concrete class; mewarisi `Person` dan mengimplementasikan `Login`. |
| `Role` | `model/Role.java` | Enum tetap `ADMIN` / `USER`; nilainya disimpan pada kolom `customer.role`, tanpa tabel atau layer DAO/controller tersendiri. |
| `Rekening` | `model/Rekening.java` | Abstract class; menjadi parent dua jenis rekening. |
| `RekeningBank` | `model/RekeningBank.java` | Concrete class turunan `Rekening`. |
| `VirtualAccount` | `model/VirtualAccount.java` | Concrete class turunan `Rekening`. |
| `Transaksi` | `model/Transaksi.java` | Concrete class transaksi. |

`Login` adalah interface sehingga dikecualikan dari layer UI/DAO. Dengan alasan yang sama, `Role` adalah enum nilai tetap, bukan entitas yang memerlukan tabel, DAO, controller, atau CRUD tersendiri; nilainya disimpan sebagai kolom `customer.role`. `Person` dan `Rekening` tetap abstract: data dasar `Person` dikelola oleh `PersonDAO` dan `PersonTableController`, sementara `RekeningDAO` menyediakan daftar seluruh rekening dan form tambah/ubah tetap berada pada layar jenis konkretnya.

Hubungan semua tabel (diagram relasi, bukan ERD) tersedia di [HUBUNGAN_TABEL.md](database/HUBUNGAN_TABEL.md) dan sebagai gambar [hubungan_tabel.svg](database/hubungan_tabel.svg).

## Penerapan materi
| Materi | Penerapan |
|---|---|
| TM12 Joined Table | `person` + `customer`; `rekening` + `rekening_bank` + `virtual_account` (PK child = FK ke parent, `ON DELETE CASCADE`). Kolom `rekening.jenis` = discriminator. |
| TM12 DAO | Seluruh SQL dipindah dari controller ke DAO. Insert/update yang menyentuh parent + child berjalan dalam satu transaksi (commit/rollback). |
| TM13 Abstract | `Person.validate()` (di-implement `Customer`: username, password, no. HP) dan `Rekening.calcBiayaAdmin()` (di-implement `RekeningBank` dan `VirtualAccount`). |
| TM13 Interface | `Login` (signUp/signIn) tetap diimplementasikan `Customer` untuk versi CLI. |
| TM13 Association | `Rekening` -> `Customer` (pemilik, FK `customer_id`); `Transaksi` -> `Rekening` (pengirim & penerima, FK). DAO menyusun kembali objeknya lewat JOIN / pencocokan id. |
| TM13 UI Tab Style | Login form -> dashboard dengan sidebar + `TabPane` (satu menu = satu tab), tema di `style.css`. |
