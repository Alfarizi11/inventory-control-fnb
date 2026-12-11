# Blueprint Sistem Inventaris F&B

Versi 2.0 | 11 Desember 2026

## 1. Tujuan dan acuan

Sistem menggantikan pencatatan penerimaan, pemakaian, penjualan menu, dan stock opname harian di spreadsheet dengan aplikasi inventaris yang menyimpan transaksi dan hasil hitung secara terstruktur. Acuan proses lapangan adalah [`INVENTORY_SYSTEM_SPEC.md`](INVENTORY_SYSTEM_SPEC.md); DDL, seed, dan contoh hitung ada di [`db_inventory_opname.sql`](../db_inventory_opname.sql). Blueprint ini menggabungkan kebutuhan form tersebut dengan hak akses serta implementasi Spring Boot.

### Batas sistem

- Database yang digunakan bernama `db_inventory_opname`.
- Operasi berjalan untuk **satu outlet**. Tidak ada tabel `master_cabang`, kolom `cabang_id`, atau filter cabang pada transaksi dan opname.
- Satu baris opname diidentifikasi dengan `(tanggal, bahan_id)`.
- Penjualan menu satuan maupun paket mengurangi bahan melalui BOM dan faktor yield.
- Semua kuantitas opname dihitung dalam UOM stok bahan. Jumlah fisik nol harus dapat dibedakan dari belum dihitung.
- Purchasing membuat PO dan mencatat penerimaan. Manager mencatat stok keluar dan opname. Hanya System Owner yang mengelola master, user, dan konfigurasi.

## 2. Aktor dan hak akses

Permission disimpan sebagai data, tidak hanya disimpulkan dari nama role. Sistem menyatukan permission role dengan override per user; `DENY` mengalahkan permission role, `ALLOW` memberi akses tambahan, dan tanpa permission akses ditolak. Pemeriksaan dilakukan di Spring Security untuk halaman web dan API; kontrol tampilan hanya membantu navigasi.

| Fitur | Admin / System Owner | Purchasing / Purchaser | Manager / Operasional |
|---|---|---|---|
| Dashboard | Lihat | Lihat | Lihat |
| User, role, dan permission per user | Kelola, nonaktifkan | Tidak ada akses | Tidak ada akses |
| Konfigurasi sistem dan backup/restore | Kelola | Tidak ada akses | Tidak ada akses |
| Master bahan, produk, menu, resep, harga, supplier | Kelola | Lihat bahan dan supplier | Lihat bahan dan resep |
| Saldo stok saat ini | Lihat | Lihat | Lihat |
| Purchase Order | Kelola | Buat dan kelola | Tidak ada akses |
| Barang masuk | Catat | Catat | Tidak ada akses |
| Barang keluar / pemakaian / waste | Catat | Tidak ada akses | Catat |
| Riwayat barang masuk dan keluar | Lihat | Lihat | Lihat |
| Input dan hitung stock opname | Lihat/kelola | Tidak ada akses | Input dan hitung |
| Laporan opname, selisih, waste, shrinkage | Semua laporan | Tidak ada akses | Lihat |
| Rekap harian, mingguan, bulanan | Semua laporan | Tidak ada akses | Lihat |
| Hapus transaksi | Tidak menghapus fisik; koreksi dengan reversal | Tidak | Tidak |

Role aplikasi: `ROLE_SYSTEM_OWNER`, `ROLE_PURCHASING`, `ROLE_MANAGER`. Kode permission inti: `USER_MANAGE`, `SYSTEM_CONFIG`, `BACKUP_RESTORE`, `PRODUCT_READ`, `PRODUCT_MANAGE`, `STOCK_READ`, `STOCK_IN`, `PURCHASE_ORDER_MANAGE`, `STOCK_OUT`, `STOCK_HISTORY_READ`, `STOCK_OPNAME_MANAGE`, `STOCK_OPNAME_REPORT`, `DAILY_REPORT_READ`, `SUPPLIER_READ`, `SUPPLIER_MANAGE`, `REPORT_READ`, dan `ALERT_MANAGE`.

## 3. Alur kerja

1. **Persiapan master:** System Owner mengelola bahan, SKU, kategori, kelompok bahan, UOM beli/stok, faktor konversi, faktor yield, produk jual, dan komposisi BOM. Purchasing serta Manager hanya membaca data master.
2. **Pembelian:** Purchasing memilih supplier dan bahan, mengisi jumlah serta harga, lalu menyimpan PO. Nomor PO unik dan status awal `ORDERED`.
3. **Penerimaan:** Purchasing mencatat bahan yang benar-benar diterima, supplier, jumlah dalam UOM beli, nomor batch, harga beli, dan tanggal kedaluwarsa bila berlaku. Penerimaan menambah saldo dan membuat mutasi `IN`.
4. **Pemakaian:** Manager menginput barang keluar untuk produksi, penjualan, waste, atau pemakaian non-resep. Proses penjualan paket memakai komponen BOM dan alokasi FEFO untuk batch yang memiliki masa kedaluwarsa.
5. **Opname:** Manager menghitung stok sistem, memasukkan hasil fisik, lalu meninjau selisih dan catatan. Sistem menyimpan actual serta variance; penyesuaian stok dicatat sebagai transaksi baru, bukan menghapus riwayat.
6. **Pelaporan:** Manager melihat rekap operasional dan laporan opname. System Owner dapat melihat seluruh laporan serta mengatur akun dan permission.

## 4. Database `db_inventory_opname`

### 4.1 Tabel master dan akses

| Tabel | Field penting | Aturan |
|---|---|---|
| `master_uom` | `uom_id`, `nama_uom` | Nama satuan unik; berisi Pcs, Pack, Donatsu, Sak, Liter, Gr, Kg, Ml, dan satuan form lainnya. |
| `master_bahan` | `bahan_id`, `sku`, `nama_bahan`, `kategori`, `kelompok_bahan`, `uom_beli_id`, `uom_stok_id`, `base_unit`, `conversion_unit`, `konversi_beli_ke_stok`, `faktor_yield_resep`, `current_stock`, `min_stock`, `harga_beli`, `harga_jual`, `is_perishable`, `is_active`, `created_at`, `updated_at` | SKU/nama unik; kelompok `BAHAN_RESEP` atau `NON_RESEP`; faktor konversi dan yield harus positif. Tidak menyimpan cabang. |
| `master_produk_jual` | `id`, `product_code`, `product_name`, `tipe_menu`, `harga_jual`, `is_active`, timestamp | `product_code` unik; tipe `SATUAN` atau `PAKET`. |
| `master_resep` | `resep_id`, `recipe_id`, `product_code`, `bahan_id`, `qty_pakai` | Relasi produk/menu dan bahan; pasangan produk-bahan unik; `qty_pakai` positif. |
| `suppliers` | `id`, `name`, `contact_name`, `phone`, `email`, `lead_time_days`, `active` | Supplier aktif dapat dipilih pada PO dan penerimaan. |
| `users` | `id`, `username`, `password_hash`, `enabled` | Password disimpan sebagai BCrypt; akun dapat dinonaktifkan. |
| `roles` | `id`, `role_name`, `description` | Tiga role operasional pada Bagian 2. |
| `permissions` | `id`, `permission_code`, `description` | Satu baris untuk tiap hak akses fitur. |
| `user_roles` | `user_id`, `role_id` | Relasi user dan role. |
| `role_permissions` | `role_id`, `permission_id` | Permission bawaan setiap role. |
| `user_permissions` | `id`, `user_id`, `permission_id`, `decision` | Override per fitur: `ALLOW` atau `DENY`; satu override per user dan permission. |

### 4.2 Tabel transaksi lapangan

| Tabel | Field penting | Aturan |
|---|---|---|
| `transaksi_penjualan` | `penjualan_id`, `tanggal`, `channel`, `product_code`, `qty_terjual`, `created_at` | Channel: `Dine In 1`, `TA 1`, `Dine In 2`, `TA 2`; kuantitas positif. Tidak ada `cabang_id`. |
| `transaksi_barang_masuk` | `barang_in_id`, `tanggal`, `bahan_id`, `qty_masuk`, `uom_id`, `supplier_id`, `purchase_order_line_id`, `konversi_beli_snapshot`, `batch_number`, `harga_beli`, `keterangan`, `created_by`, `created_at` | Catat jumlah dalam satuan beli; hitung `Stock In` dengan faktor konversi snapshot ke UOM stok. Supplier dan detail penerimaan dapat ditautkan ke PO. |
| `transaksi_mutasi_keluar` | `mutasi_id`, `tanggal`, `bahan_id`, `jenis_transaksi`, `qty`, `uom_id`, `catatan`, `created_at` | Tipe: `MUTASI_MASUK`, `MUTASI_KELUAR`, `PEMAKAIAN_NON_RESEP`, `WASTE`; kuantitas disimpan positif. |
| `stock_opname_harian` | `opname_id`, `tanggal`, `bahan_id`, `beginning_stock`, `stock_in`, `sold_atau_out`, `mutasi_net`, `system_stock`, `actual_stock`, `variance_qty`, `is_counted`, `catatan_selisih`, `updated_at` | Unik `(tanggal, bahan_id)`; `actual_stock`/`variance_qty` NULL sebelum hitung fisik; semua kuantitas memakai UOM stok. |
| `purchase_orders` | `id`, `order_number`, `supplier_id`, `status`, `notes`, `created_by`, `created_at` | Nomor PO unik; status `DRAFT`, `ORDERED`, `PARTIALLY_RECEIVED`, `RECEIVED`, atau `CANCELLED`. |
| `purchase_order_lines` | `id`, `purchase_order_id`, `item_id`, `quantity`, `unit_price`, `received_quantity` | Jumlah pesanan positif; referensi ke PO dan bahan. |

### 4.3 Tabel aplikasi

Migrasi Spring Boot menyediakan tabel operasional untuk fitur aplikasi yang sudah ada: `items`, `item_batches`, `stock_movements`, `menu_packages`, `package_components`, `alert_notifications`, dan `app_stock_opname_harian`. Tabel tersebut berada di database `db_inventory_opname`; snapshot opname aplikasi memakai `items` dan ledger aplikasi, sedangkan `transaksi_*` dan `stock_opname_harian` menyimpan struktur form lapangan berbasis `master_bahan`. Kedua jalur opname sengaja memakai tabel berbeda karena foreign key bahan dan sumber transaksinya berbeda. Jangan menjumlahkan ledger dan tabel transaksi yang sama dua kali. Penyatuan penuh seluruh layar aplikasi ke nama tabel lapangan dilakukan melalui migrasi lanjutan yang memindahkan data dan tidak mengubah riwayat.

## 5. Rumus stock opname

Hitung semua kuantitas dalam `master_bahan.uom_stok_id` untuk satu tanggal dan bahan:

```text
Beginning = actual_stock tanggal sebelumnya; 0 jika belum ada hitungan sebelumnya
Stock In  = SUM(qty_masuk × konversi_beli_ke_stok)
Sold      = SUM(qty_terjual × qty_pakai) / faktor_yield_resep
            untuk bahan BAHAN_RESEP, semua produk dan channel
Out       = SUM(qty) untuk MUTASI_KELUAR, PEMAKAIAN_NON_RESEP, dan WASTE
            yang dicatat sebagai pemakaian non-resep
Mutasi Net = SUM(qty) untuk MUTASI_MASUK
System Stock = Beginning + Stock In - Sold/Out + Mutasi Net
Variance     = Actual Stock - System Stock
```

Untuk bahan `BAHAN_RESEP`, `sold_atau_out` berisi Sold dari BOM ditambah Out manual yang dicatat untuk bahan tersebut. Untuk `NON_RESEP`, kolom itu berisi Out manual. `MUTASI_KELUAR` hanya dikurangi sekali melalui `sold_atau_out`; `mutasi_net` pada rumus ini hanya berisi `MUTASI_MASUK`. Nilai actual tidak boleh ditimpa oleh proses hitung ulang. Selisih negatif menunjukkan kekurangan fisik; selisih positif menunjukkan kelebihan fisik.

## 6. Konversi, BOM, dan konsistensi

- Penerimaan dikonversi memakai `konversi_beli_ke_stok`; transaksi perlu menyimpan faktor konversi yang berlaku agar perubahan master tidak mengubah histori.
- BOM menyimpan `qty_pakai` per porsi/menu. Untuk bahan dengan faktor yield, pembagian yield dilakukan tepat satu kali setelah total takaran penjualan dijumlahkan.
- Semua channel penjualan dijumlahkan untuk pemakaian bahan, tetapi rincian channel tetap disimpan untuk pelaporan.
- Validasi menolak jumlah nol/negatif, UOM yang tidak cocok, BOM kosong untuk menu yang mengurangi stok, dan bahan/menu nonaktif.
- Dokumen transaksi yang sudah diposting tidak dihapus fisik. Koreksi dilakukan dengan reversal atau transaksi koreksi yang merujuk sumbernya.
- Opname harian memakai snapshot yang mempertahankan actual fisik saat perhitungan diulang.

## 7. Penerapan hak akses pada aplikasi

Spring Security menerapkan permission server-side untuk setiap halaman dan endpoint API. Rute inti:

| Rute | Permission |
|---|---|
| `/users/**` | `USER_MANAGE` |
| `/purchase-orders/**` | `PURCHASE_ORDER_MANAGE` |
| `/settings/**` | `SYSTEM_CONFIG` |
| `/backups/**` | `BACKUP_RESTORE` |
| `GET /items/**`, `GET /packages/**` | `PRODUCT_READ` |
| `POST /items/**`, ubah resep/menu | `PRODUCT_MANAGE` |
| `GET /suppliers/**` | `SUPPLIER_READ` |
| `POST /suppliers/**` | `SUPPLIER_MANAGE` |
| `/goods-in/**` | `STOCK_IN` |
| `/goods-out/**`, proses menu/penjualan | `STOCK_OUT` |
| `/adjustments/**` dan API adjustment | `STOCK_OPNAME_MANAGE` |
| Riwayat mutasi API | `STOCK_HISTORY_READ` |
| `/reports/**` | `REPORT_READ` |
| `/alerts/**` | `ALERT_MANAGE` |

Manager tidak diberi endpoint untuk membuat akun, mengubah master, atau menghapus transaksi. Purchasing tidak diberi endpoint stok keluar, opname, master tulis, atau penghapusan. Penghapusan akun menggunakan nonaktifkan; akun System Owner terakhir tidak dapat dinonaktifkan.

## 8. Menjalankan aplikasi

Jalankan dari folder proyek:

```sh
mvn spring-boot:run
```

Tanpa profil tambahan, aplikasi memakai H2 file lokal bernama `data/db_inventory_opname` dan migrasi menyiapkan tabel serta akun demo. Untuk MySQL/MariaDB, aktifkan profil `mysql`; default URL mengarah ke database `db_inventory_opname` di `localhost:3306`, dengan `DB_USERNAME` dan `DB_PASSWORD` sebagai konfigurasi koneksi. Jalankan `db_inventory_opname.sql` lebih dahulu bila membuat skema MySQL secara manual. Migrasi baru menggunakan versi berikutnya dan tidak mengubah file migrasi lama.

Akun awal lokal: `owner`, `purchasing`, `manager`, dengan password `Halo123`. Ganti password awal setelah login. Akun lama gudang dan kasir dinonaktifkan oleh migrasi; transaksi historisnya tetap tersimpan.

## 9. Kriteria penerimaan

1. Database aktif bernama `db_inventory_opname`; tidak ada tabel atau kolom cabang pada skema form dan rumus opname.
2. `(tanggal, bahan_id)` menjamin hanya satu ringkasan opname harian untuk setiap bahan.
3. Rumus stock in, Sold/Out, Mutasi, System Stock, dan Variance mengikuti Bagian 5 dan hasilnya memakai UOM stok.
4. Actual belum dihitung berbeda dari actual bernilai nol.
5. Role bawaan sesuai matriks di Bagian 2 dan override ALLOW/DENY tersimpan per user serta ditegakkan di halaman dan API.
6. Manager tidak dapat melakukan operasi Purchasing atau mengubah master; Purchasing tidak dapat melakukan opname atau stok keluar.
7. `mvn spring-boot:run` menjalankan profil lokal tanpa menyiapkan server database atau profil secara manual.
