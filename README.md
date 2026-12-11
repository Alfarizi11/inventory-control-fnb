# Prototype F&B Inventory

Web app dan REST API berbasis Java 21, Spring Boot 3.4, Spring Data JPA, Flyway, Thymeleaf, dan H2 untuk penggunaan lokal. MySQL/MariaDB tersedia melalui profil opsional. Source mengikuti root package `com.inventori.fnb` dengan lapisan `config`, `controller`, `dto`, `entity`, `exception`, `repository`, `restcontroller`, `scheduler`, dan `service`. Blueprint kebutuhan lengkap berada di `docs/BLUEPRINT_SISTEM_INVENTARIS_FNB.md`.

## Akun demo dan session

Akun awal memakai username `owner`, `purchasing`, dan `manager`; password lokal masing-masing adalah `Halo123`. Role lama gudang dan kasir dinonaktifkan oleh migrasi, tanpa menghapus data transaksi. Password awal disimpan dalam bentuk hash BCrypt. Session memakai cookie HttpOnly dan SameSite=Lax. Atur `SESSION_COOKIE_SECURE=true` bila aplikasi diakses melalui HTTPS.

## Menjalankan aplikasi

Pastikan Java 21 atau lebih baru dan Maven sudah tersedia. Dari folder `inventory-control-fnb`, jalankan:

```sh
mvn spring-boot:run
```

Aplikasi membuat database H2 lokal `data/db_inventory_opname` dan mengisi data awal saat pertama dijalankan. Buka `http://localhost:8080/` dan masuk dengan akun demo yang dijelaskan di atas.

Untuk memakai MySQL/MariaDB, buat database bernama `db_inventory_opname`, lalu jalankan profil MySQL:

```sh
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

Profil MySQL memakai `localhost:3306`, user `root`, dan password kosong secara default. Sesuaikan `DB_URL`, `DB_USERNAME`, dan `DB_PASSWORD` bila perlu. File `db_inventory_opname.sql` membuat database beserta seed form lapangan; Flyway menyiapkan tabel runtime, permission, dan tabel form lapangan pada migrasi V5/V6 saat aplikasi dijalankan.

Flyway membuat skema dan data demo secara otomatis untuk H2 maupun MySQL. Pada database MySQL lama yang belum memiliki riwayat Flyway, baseline dibuat pada versi 4 agar migrasi peran dan izin versi 5 dapat berjalan tanpa mengulang seed. Hibernate tidak mengubah skema otomatis.

Dashboard REST API tersedia di `http://localhost:8080/api/v1`; Swagger UI tersedia di `/swagger-ui.html`.

## Menjalankan dengan Docker

`docker compose up --build` menjalankan aplikasi menggunakan profil MySQL yang terhubung ke MariaDB host melalui `host.docker.internal`. Pastikan database `db_inventory_opname` sudah ada, MariaDB mengizinkan koneksi dari Docker Desktop, dan kredensial `DB_USERNAME`/`DB_PASSWORD` mempunyai hak akses ke database tersebut.

## Endpoint inventaris

API memerlukan autentikasi melalui akun aplikasi. Hak akses endpoint mengikuti permission untuk role Admin/System Owner, Purchasing, dan Manager. Akun disimpan di database yang sama.

| Method | Endpoint | Fungsi |
|---|---|---|
| `GET` | `/api/v1/items` | Daftar barang dan saldo |
| `POST` | `/api/v1/items` | Buat barang |
| `POST` | `/api/v1/items/{id}/receipts` | Terima barang dan buat batch |
| `POST` | `/api/v1/items/{id}/issues` | Pengeluaran manual dengan FEFO |
| `POST` | `/api/v1/items/{id}/adjustments` | Adjustment stok dengan alasan |
| `GET` | `/api/v1/stock-movements` | Riwayat mutasi per batch |
| `GET/POST` | `/api/v1/packages` | Baca/buat menu paket dan komposisi |
| `POST` | `/api/v1/packages/{id}/produce` | Produksi porsi, potong BOM secara atomik |
| `POST` | `/api/v1/pos/orders/{id}` | Endpoint integrasi order POS |
| `GET` | `/api/v1/reports/stock-movements/export.csv` | Ekspor mutasi stok ke CSV |
| `GET` | `/api/v1/reports/stock-movements/export.pdf` | Ekspor mutasi stok ke PDF |
| `GET` | `/stock-movements` | Riwayat mutasi untuk Purchasing dan Manager |
| `GET/POST` | `/purchase-orders` | Lihat dan buat PO untuk Admin dan Purchasing |
| `GET/POST` | `/adjustments` | Lihat ringkasan dan input hitung fisik stock opname untuk Admin dan Manager |
| `GET` | `/reports/opname` | Lihat laporan hasil stock opname |

System Owner dapat mengatur override permission per fitur untuk setiap akun. Kuantitas resep memakai satuan dasar bahan dan merupakan kebutuhan per porsi. Produksi beberapa porsi gagal seluruhnya jika stok satu komponen tidak cukup.
