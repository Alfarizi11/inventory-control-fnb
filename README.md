# Prototype F&B Inventory

Web app dan REST API berbasis Java 21, Spring Boot 3.4, Spring Data JPA, Flyway, Thymeleaf, dan MariaDB. Source mengikuti root package `com.inventori.fnb` dengan lapisan `config`, `controller`, `dto`, `entity`, `exception`, `repository`, `restcontroller`, `scheduler`, dan `service`. Blueprint kebutuhan lengkap berada di `docs/BLUEPRINT_SISTEM_INVENTARIS_FNB.md`.

## Akun demo dan session

Akun demo memakai username `superadmin`, `warehouse`, `purchasing`, `cashier`, dan `manager`; password lokal masing-masing adalah `Halo123`. Bootstrap menyimpan password dalam bentuk hash BCrypt. Session memakai cookie HttpOnly dan SameSite=Lax. Atur `SESSION_COOKIE_SECURE=true` bila aplikasi diakses melalui HTTPS.

## Menjalankan dengan XAMPP/MariaDB

1. Jalankan layanan **MySQL** di XAMPP, lalu pastikan database `fnb_inventory` sudah ada.
2. Secara default aplikasi memakai `localhost:3306`, user `root`, dan password kosong (default XAMPP). Ubah `DB_USERNAME` dan `DB_PASSWORD` jika akun MariaDB Anda berbeda.
3. Dari folder `Prototype.FNB`, jalankan `./run-local.ps1`.
4. Buka `http://localhost:8080/`. Gunakan password `Halo123` untuk akun demo.

Flyway memakai lokasi `db/migration-mysql` dan tabel riwayat `flyway_schema_history_mariadb`. Saat dipakai pada database berisi tabel, Flyway membuat baseline baru pada versi 3 sehingga data yang sudah ada tidak di-seed ulang. Hibernate tidak mengubah skema otomatis; database yang dipakai perlu memiliki tabel inventaris aplikasi.

Dashboard REST API tersedia di `http://localhost:8080/api/v1`; Swagger UI tersedia di `/swagger-ui.html`.

## Menjalankan dengan Docker

`docker compose up --build` menjalankan aplikasi yang terhubung ke MariaDB host melalui `host.docker.internal`. Pastikan MariaDB mengizinkan koneksi dari Docker Desktop dan kredensial `DB_USERNAME`/`DB_PASSWORD` mempunyai akses ke `fnb_inventory`. Untuk XAMPP lokal, menjalankan `./run-local.ps1` lebih sederhana.

## Endpoint inventaris

Semua endpoint memerlukan HTTP Basic:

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

Contoh membuat bahan:

```sh
curl -u admin:local-dev-change-this-password -H "Content-Type: application/json" \
  -d '{"name":"Ayam fillet","baseUnit":"g","minimumStock":1000}' \
  http://localhost:8080/api/v1/items
```

Contoh membuat resep:

```json
{
  "name": "Rice Bowl Ayam",
  "items": [
    { "itemId": 1, "quantity": 150 },
    { "itemId": 2, "quantity": 200 }
  ]
}
```

Kuantitas resep memakai satuan dasar bahan dan merupakan kebutuhan per porsi. Produksi beberapa porsi gagal seluruhnya jika stok satu komponen tidak cukup.
