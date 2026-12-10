# Blueprint Teknis Sistem Inventaris Perusahaan F&B

Versi 1.0 | 1 Desember 2026

## 1. Konteks dan asumsi proyek

Data bisnis spesifik belum diberikan, sehingga blueprint memakai asumsi berikut sebagai konfigurasi awal, bukan fakta tentang perusahaan:

| Aspek | Asumsi rancangan | Dampak pada sistem |
|---|---|---|
| Profil perusahaan | Brand F&B belum ditentukan; rancangan ditujukan untuk restoran/kafe/cloud kitchen/katering | Nama perusahaan, kategori menu, dan aturan operasional disimpan sebagai master/configuration, bukan ditanam di kode |
| Skala | Jumlah gudang dan outlet belum ditentukan; sistem dirancang multi-lokasi sejak awal | Saldo, role, laporan, penerimaan, dan pemenuhan order selalu terikat ke lokasi |
| Pengguna | Admin Sistem, Manajer Inventaris/Operasional, Kepala/Petugas Gudang, Purchasing, Supervisor Dapur, Kasir/POS, Auditor/Viewer | Role pada bagian 2 adalah baseline; perusahaan dapat mengubah assignment permission tanpa mengubah aturan stok |
| Metode pengeluaran | FEFO untuk bahan dengan tanggal kedaluwarsa; FIFO berdasarkan tanggal penerimaan untuk stok tanpa expired | Alokasi batch otomatis memakai FEFO/FIFO, dan override memerlukan permission serta alasan |
| Akuntansi biaya | Belum dipilih; moving average/FIFO cost belum ditetapkan | Blueprint mengatur kuantitas dan audit stok, belum menjadi subledger akuntansi atau kalkulasi HPP resmi |
| Teknologi | Mengikuti repo: Java 17, Spring Boot, Spring MVC, Spring Data JPA, PostgreSQL, Flyway, Thymeleaf | Implementasi target berupa web app Java; API REST menjadi kontrak integrasi, PostgreSQL menyimpan transaksi |
| POS | Target integrasi melalui API/webhook dengan idempotency key; input order manual menjadi fallback operasional | Tidak mengikat ke vendor POS tertentu; adapter POS dapat ditambahkan per vendor. Order manual tetap melewati validasi dan audit yang sama |

Sebelum produksi, pemilik proses perlu menetapkan nama/legal entity, jumlah dan tipe lokasi, siapa yang boleh approve, batas toleransi opname, kebijakan reservation atau issue saat order dikonfirmasi, metode valuasi biaya, zona waktu, dan vendor POS. Semua parameter yang belum diputuskan harus dapat dikonfigurasi atau dicatat sebagai keputusan implementasi.

## 2. Alasan bisnis dan hasil yang dituju

Bahan perishable dan menu dengan banyak komponen membuat kesalahan kecil pada tanggal kedaluwarsa atau konsumsi resep berdampak langsung pada food waste, shrinkage, dan ketersediaan menu. Karena itu, setiap penerimaan, pemakaian, waste, koreksi, dan pemenuhan order harus tercermin pada saldo yang dapat ditelusuri; batch perishable harus dipilih menurut FEFO; dan order paket harus mengonsumsi seluruh komponen BOM secara otomatis sebagai satu transaksi.

| Tujuan bisnis | Dukungan sistem | Indikator yang dipantau |
|---|---|---|
| Mengurangi food waste | Pelacakan lot/expired, alert bertahap, FEFO, pencatatan waste dengan alasan | Kuantitas/nilai waste per periode, item/lokasi, dan alasan; kuantitas yang expired sebelum terpakai |
| Mengurangi shrinkage dan selisih stok | Ledger immutable, opname per lot/lokasi, approval selisih, audit actor dan referensi | Nilai absolut selisih opname dibagi total pemakaian atau saldo; jumlah adjustment menurut alasan |
| Mencegah kehabisan stok saat sibuk | Saldo on-hand/available real-time, reservation order, alert minimum, saran restock | Jumlah kejadian stockout, order/menu gagal dipenuhi karena bahan, dan durasi item di bawah minimum |
| Mempercepat keputusan restock | Konsumsi historis, stok tersedia, supplier/lead time, minimum order opsional | Jumlah rekomendasi restock yang disetujui, waktu dari alert ke PO/penerimaan, dan stockout selama lead time |
| Menjaga ketepatan pemakaian menu paket | BOM berversi, kalkulasi kebutuhan berdasarkan porsi/yield, idempotency POS | Selisih konsumsi teoritis resep terhadap issue aktual; order ganda yang berhasil dicegah |

Angka target KPI ditetapkan setelah baseline dikumpulkan; blueprint tidak mengasumsikan persentase pengurangan atau SLA tertentu. Laporan harus menyediakan pembanding per periode dan lokasi agar manajemen dapat menetapkan target realistis.

### Logika rekomendasi pembelian ulang

Untuk setiap item-lokasi, sistem dapat menghitung rata-rata pemakaian harian dari periode historis yang dapat dikonfigurasi, mengabaikan transaksi reversal dan memisahkan waste dari konsumsi normal. Titik pemesanan yang disarankan adalah `rata_rata_pemakaian_harian × lead_time_hari + safety_stock`. Ketika `available_stock` mencapai atau kurang dari titik pemesanan, sistem membuat rekomendasi, bukan purchase order otomatis. Kuantitas saran mempertimbangkan target coverage, stok dalam perjalanan yang sudah dikonfirmasi, minimum order supplier, dan pembulatan kemasan beli. Manajer/Purchasing meninjau saran sebelum membuat pesanan.

Parameter periode historis, lead time, safety stock, target coverage, dan minimum order harus dapat diatur per item, supplier, dan lokasi bila relevan. Sistem harus menampilkan komponen perhitungan dan waktu data terakhir diperbarui supaya rekomendasi dapat dijelaskan dan dikoreksi.

## 3. Tujuan dan ruang lingkup

Sistem menjadi sumber data stok bahan baku dan barang untuk kegiatan gudang, dapur, pembelian, dan penjualan menu. Setiap perubahan kuantitas harus dapat ditelusuri ke transaksi dan pengguna yang mencatatnya. Sistem mendukung satu perusahaan dengan banyak lokasi penyimpanan, satuan beli dan pakai yang berbeda, pelacakan lot/expired, serta pemakaian bahan otomatis saat order menu dikonfirmasi.

Dokumen ini menetapkan rancangan target. Implementasi yang ada di repositori saat ini baru mencakup fondasi `ingredients`, `stock_movements`, resep menu, penerimaan sederhana, dan pemakaian resep. Master kategori/satuan/supplier, batch, gudang, RBAC aplikasi, workflow persetujuan, laporan/ekspor, dan integrasi order masih merupakan pekerjaan lanjutan.

### Asumsi bisnis

- Kuantitas stok disimpan dalam **satuan dasar** per barang (contoh: gram, ml, pcs); konversi pembelian ke satuan dasar harus eksplisit.
- Stok dipisahkan per gudang dan, bila perlu, per lokasi/bin serta batch.
- Transaksi yang sudah diposting tidak dihapus atau diedit langsung. Koreksi dilakukan dengan transaksi pembalik atau adjustment beralasan.
- Order berstatus draft tidak mengubah stok. Saat order dikonfirmasi, sistem memvalidasi dan memesan/mengurangi bahan secara atomik sesuai kebijakan stok di bawah.
- Pemakaian resep menggunakan lot FEFO (First Expired, First Out) untuk bahan yang punya tanggal kedaluwarsa.
- Nilai biaya/HPP dan akuntansi pembelian berada di luar cakupan tahap pertama, tetapi model pergerakan menyediakan dasar untuk penambahan valuasi.

## 4. Aktor dan hak akses (RBAC)

RBAC diterapkan pada API dan UI; akses ditolak secara default. Role diberikan kepada user per perusahaan/lokasi, dan aksi penting dicatat pada audit log.

| Role | Hak utama |
|---|---|
| Admin Sistem | Pengaturan perusahaan, lokasi, user, role, satuan, parameter notifikasi; tidak otomatis menyetujui transaksi sendiri |
| Manajer Inventaris | Melihat seluruh stok/laporan, mengelola master barang/supplier, menyetujui adjustment dan transaksi melewati ambang |
| Petugas Gudang | Mencatat penerimaan, transfer, barang keluar, hitung opname; tidak mengubah transaksi posted |
| Purchasing | Mengelola supplier dan draft penerimaan/pesanan; tidak memposting penyesuaian stok |
| Supervisor Dapur | Mengelola resep/BOM, melihat ketersediaan bahan, menyetujui penggantian resep |
| Kasir / Integrasi POS | Membuat dan mengonfirmasi order menu melalui endpoint terbatas; tidak mengakses master/admin |
| Auditor / Viewer | Akses baca sesuai cakupan lokasi dan ekspor laporan yang diizinkan |

Contoh permission: `ITEM_READ`, `ITEM_MANAGE`, `SUPPLIER_MANAGE`, `GOODS_RECEIVE`, `GOODS_ISSUE`, `STOCK_COUNT`, `ADJUSTMENT_APPROVE`, `RECIPE_MANAGE`, `ORDER_CONFIRM`, `REPORT_READ`, `REPORT_EXPORT`, `USER_ADMIN`. Pemeriksaan mencakup permission, perusahaan, dan lokasi; menyembunyikan tombol di UI bukan kontrol keamanan.

## 5. Modul dan kebutuhan fungsional

### 5.1 Master data

- Barang memiliki SKU unik per perusahaan, nama, kategori, tipe (bahan/kemasan/produk), satuan dasar, status aktif, batas minimum/reorder point, serta atribut pelacakan lot dan tanggal kedaluwarsa.
- Satuan ukur dikelompokkan menurut dimensi (massa, volume, jumlah). Konversi disimpan sebagai faktor positif dari satuan alternatif ke satuan dasar. Konversi lintas dimensi dilarang tanpa aturan khusus yang tervalidasi.
- Kategori dapat bertingkat dan tidak boleh dihapus bila masih direferensikan.
- Supplier menyimpan kode, nama legal, kontak, alamat, status, catatan, serta hubungan ke riwayat penerimaan. Riwayat pasokan diturunkan dari transaksi posted, bukan disalin sebagai data terpisah.
- Resep/BOM memiliki kode/nama menu, versi, hasil (yield/porsi), masa berlaku, status draft/aktif/nonaktif, dan baris komponen dengan kuantitas dalam satuan dasar. Versi aktif yang sudah dipakai order tidak ditimpa; perubahan menghasilkan versi baru.

### 5.2 Transaksi stok

- **Barang masuk (Goods Receipt):** pilih supplier, gudang, referensi dokumen, tanggal, item, kuantitas satuan beli, konversi, biaya opsional, lot dan tanggal kedaluwarsa. Validasi lot/expired diwajibkan untuk barang yang ditandai perlu pelacakan. Posting menambah saldo dan membuat ledger immutable.
- **Barang keluar (Goods Issue):** alasan (pemakaian internal, waste, sampel, transfer, order), gudang, kuantitas, referensi. Pemilihan batch mengikuti FEFO; user berizin dapat memilih batch lain dengan alasan.
- **Transfer gudang:** satu transaksi mengurangi sumber dan menambah tujuan; kedua sisi berhasil atau batal bersama. Transfer dapat memakai status in-transit bila operasional memerlukannya.
- **Stock opname:** buat snapshot saldo sistem per item/batch/lokasi, catat hitung fisik, simpan selisih, kirim untuk persetujuan sesuai ambang, lalu posting adjustment. Selisih positif/negatif wajib memiliki kode alasan dan catatan bila alasan `OTHER`.
- Status dokumen: `DRAFT → SUBMITTED → APPROVED → POSTED`; penolakan menuju `REJECTED`. Transaksi sederhana dapat melewati persetujuan berdasarkan konfigurasi ambang, dengan audit tetap wajib.
- Saldo tidak boleh negatif secara default. Jika perusahaan mengizinkan backorder, hal itu harus berupa kebijakan eksplisit per lokasi dan tidak boleh menyebabkan batch negatif.

### 5.3 Notifikasi

- Stok menipis bila saldo tersedia (on-hand dikurangi reserved) mencapai atau di bawah reorder point. Buat satu alert aktif per barang/lokasi, tutup otomatis setelah stok pulih, dan hindari pengiriman berulang setiap polling.
- Peringatan expired dikirim berdasarkan horizon yang dapat dikonfigurasi (contoh 30, 14, 7, 1 hari) dan hanya untuk sisa batch positif. Barang expired ditandai tidak dapat dipakai/diissue untuk order; penanganan karantina atau waste menjadi transaksi terpisah.
- Alert disimpan dalam sistem; email merupakan kanal opsional. Kegagalan email tidak boleh membatalkan transaksi stok.

### 5.4 Laporan dan ekspor

- **Barang terlaris:** urut berdasarkan kuantitas menu terjual atau ekuivalen bahan yang dikonsumsi pada rentang waktu dan lokasi. Laporan penjualan menu memerlukan data order/POS; laporan penggunaan bahan dapat dihitung dari ledger `ORDER_CONSUMPTION`. Filter tanggal inklusif, zona waktu perusahaan, lokasi, kategori/menu; retur dan pembatalan dikecualikan atau ditampilkan terpisah.
- **Mendekati kedaluwarsa:** batch dengan `expiry_date` dari hari ini sampai hari ini + N, saldo batch positif; tampilkan item, lokasi, lot, saldo, tanggal, dan sisa hari. Barang expired dapat ditampilkan pada bagian terpisah.
- Ekspor CSV dan PDF menggunakan filter yang sama dengan tampilan. CSV memakai UTF-8, header stabil, nilai teks di-escape dan sel yang berawalan `=`, `+`, `-`, `@` dinetralkan untuk mencegah formula injection. PDF mencantumkan nama laporan, filter, waktu pembuatan, dan halaman.
- Ekspor besar dijalankan asinkron dengan status job dan masa berlaku tautan unduh; ekspor kecil boleh langsung. Hak `REPORT_EXPORT` dan cakupan lokasi tetap diterapkan.

### 5.5 Resep/BOM dan order menu paket

- Order membawa item menu, jumlah porsi, lokasi pemenuhan, idempotency key, dan versi resep yang digunakan.
- Ketika order dikonfirmasi, sistem membaca versi resep aktif, mengalikan kebutuhan tiap komponen dengan jumlah porsi/yield, mengubah hasil ke satuan dasar, memilih lot FEFO, memeriksa saldo tersedia, lalu membuat reservation atau issue konsumsi sesuai kebijakan.
- Seluruh komponen satu order diproses dalam satu transaksi database. Jika satu bahan tidak cukup, konfirmasi gagal tanpa pengurangan sebagian. Bila reservation dipakai, stok on-hand tetap, tetapi available berkurang; saat order dipenuhi reservation dikonsumsi menjadi ledger keluar. Pembatalan melepas reservation. Jika langsung issue, pembatalan membuat transaksi reversal.
- `idempotency_key` unik mencegah webhook POS yang dikirim ulang mengurangi stok dua kali. Perubahan order setelah konfirmasi menghasilkan delta konsumsi/reversal yang tercatat, tidak mengubah ledger lama.
- Menu paket dapat memiliki BOM berlapis. Sistem menghitung komponen leaf; siklus BOM ditolak ketika versi disimpan. Sub-resep dapat diproduksi sebagai batch terpisah bila proses dapur memerlukan pelacakan hasil/yield.
- Snapshot `recipe_version_id` disimpan pada konsumsi untuk menjelaskan mengapa sejumlah stok dipakai, meskipun resep berubah kemudian.

## 6. Alur kerja utama

### 6.1 Konfigurasi barang dan resep

1. Admin membuat kategori, satuan dan konversi yang valid, lokasi gudang, serta role.
2. Manajer membuat barang dengan SKU, satuan dasar, minimum stok, dan penanda lot/expired.
3. Supervisor membuat versi resep draft, memasukkan komponen dan jumlah per yield, lalu mengaktifkannya. Validasi menolak komponen nonaktif, kuantitas nol/negatif, satuan tak kompatibel, atau siklus BOM.

### 6.2 Penerimaan barang

1. Petugas membuat draft penerimaan dengan supplier dan referensi PO/surat jalan.
2. Sistem mengonversi jumlah satuan beli ke satuan dasar dan meminta lot/expired yang diperlukan.
3. Petugas mengirim dokumen; approver memeriksa bila diwajibkan.
4. Posting menambah saldo per gudang-lot dan menulis ledger/audit dalam satu transaksi. Alert stok rendah dievaluasi ulang.

### 6.3 Order dan pemakaian bahan

1. POS mengirim order dengan idempotency key; draft tidak mengubah stok.
2. Saat konfirmasi, sistem mengunci saldo komponen dalam urutan konsisten, menghitung kebutuhan versi BOM, lalu mengecek semua bahan/lokasi.
3. Jika lolos, sistem membuat reservation atau issue FEFO untuk semua baris sekaligus dan menandai order confirmed. Jika gagal, tidak ada perubahan stok dan respons memuat bahan yang kurang.
4. Fulfillment mengonsumsi reservation. Pembatalan melepas reservation atau membuat reversal yang berpasangan.

```mermaid
flowchart TD
  A[POS atau kasir mengirim order + idempotency key] --> B{Order sudah diproses?}
  B -- Ya, key sama --> C[Kembalikan hasil sebelumnya]
  B -- Belum --> D[Validasi izin, lokasi, status order, dan versi resep]
  D --> E[Hitung kebutuhan semua komponen dalam satuan dasar]
  E --> F[Kunci saldo dan batch dalam urutan stabil]
  F --> G[Pilih lot FEFO atau FIFO]
  G --> H{Semua komponen cukup?}
  H -- Tidak --> I[Rollback penuh; kembalikan daftar bahan kurang]
  H -- Ya --> J{Kebijakan pemakaian}
  J -- Reservasi --> K[Buat reservasi per komponen dan lot]
  J -- Potong saat konfirmasi --> L[Tulis ledger keluar dan perbarui saldo]
  K --> M[Simpan snapshot BOM, audit, dan outbox alert]
  L --> M
  M --> N[Konfirmasi order dan commit]
```

### 6.4 Stock opname dan adjustment

1. Supervisor memulai sesi opname pada lokasi; snapshot saldo dibekukan sebagai saldo pembanding, transaksi baru tetap tercatat dan ditangani melalui cut-off/rekonsiliasi.
2. Petugas memasukkan hitungan per lot. Sistem menghitung selisih terhadap saldo pada cut-off.
3. Selisih di luar toleransi memerlukan approver berbeda dari pembuat; alasan dan lampiran bukti dapat diwajibkan.
4. Posting menghasilkan adjustment ledger dan memperbarui saldo. Sesi ditutup dan tidak dapat diedit.

### 6.5 Alert dan laporan

1. Setiap posting, pembatalan/reversal, dan perubahan reservation menghitung ulang saldo tersedia serta membuka/menutup alert stok rendah.
2. Job terjadwal memindai batch mendekati expired di zona waktu perusahaan dan membuat/memperbarui alert.
3. User memilih periode/lokasi, melihat laporan, lalu mengekspor CSV/PDF melalui job yang menyimpan filter dan pemilik permintaan.

## 7. Struktur database target

Semua tabel transaksi memiliki `id`, `company_id` bila multi-tenant, `created_at`, `created_by`; dokumen juga memiliki `status`, `posted_at`, `posted_by`, dan `version` untuk optimistic locking. Gunakan `NUMERIC(18,3)` (atau presisi lebih tinggi sesuai komoditas), bukan floating point. Waktu kejadian disimpan UTC; tanggal expired berupa `DATE` lokal.

| Tabel | Kolom penting dan relasi |
|---|---|
| `companies` | `id`, `name`, `timezone`, `active` |
| `users`, `roles`, `permissions`, `user_roles`, `role_permissions` | akun, role, permission; scope perusahaan/lokasi pada assignment |
| `warehouses`, `stock_locations` | gudang dan lokasi/bin; `warehouse_id`, kode unik |
| `item_categories` | `parent_id`, `code`, `name`, `active` |
| `units`, `unit_conversions` | kode, dimensi; `from_unit_id`, `to_base_factor`; faktor positif |
| `items` | `sku`, `name`, `category_id`, `base_unit_id`, `reorder_point`, `track_lot`, `track_expiry`, `active` |
| `suppliers` | kode, nama legal, kontak, alamat, status |
| `supplier_items` | supplier-item, kode barang pemasok, lead time, satuan/kemasan beli opsional |
| `goods_receipts`, `goods_receipt_lines` | supplier, lokasi, referensi, status; item, kuantitas, konversi, biaya opsional |
| `goods_issues`, `goods_issue_lines` | alasan, lokasi, referensi; kuantitas dan item |
| `lots` | `item_id`, `lot_code`, `received_at`, `expiry_date`, supplier opsional; unik sesuai kebijakan item |
| `stock_ledger` | append-only: item, lokasi, lot, `quantity_delta`, `movement_type`, `source_type`, `source_id`, waktu, actor; indeks item/lokasi/waktu dan lot |
| `stock_balances` | saldo cache per item/lokasi/lot; unique key komposit; diperbarui bersama ledger dalam transaksi dan dapat direkonsiliasi |
| `stock_reservations` | order, item/lokasi/lot, kuantitas, status `ACTIVE/CONSUMED/RELEASED`; unique order line/item/lot |
| `stock_counts`, `stock_count_lines` | snapshot/cut-off, hitung aktual per item/lokasi/lot, delta, alasan, approval |
| `stock_transfers`, `stock_transfer_lines` | lokasi sumber/tujuan, status; lot dan kuantitas; atomic atau in-transit |
| `menu_items`, `recipe_versions`, `recipe_components` | menu; versi/yield/validity/status; komponen dapat menunjuk item atau sub-resep, kuantitas dan unit |
| `orders`, `order_lines`, `order_consumptions` | external order/idempotency key/status; menu/qty; snapshot versi BOM dan alokasi lot/kuantitas |
| `stock_alerts`, `notification_outbox` | jenis, target, status; pengiriman async dengan retry idempoten |
| `audit_logs` | actor, aksi, entitas, id, waktu, alasan, request id, perubahan yang disanitasi |
| `report_export_jobs` | pemilik, jenis laporan, filter JSON, format, status, lokasi file, expiry |

`stock_ledger` adalah sumber kebenaran audit; `stock_balances` adalah proyeksi saldo untuk pembacaan cepat. Jangan mengedit/menghapus ledger posted. Perubahan saldo dan ledger selalu satu transaksi. Rekonsiliasi berkala menghitung ulang saldo dari ledger dan memberi alarm bila berbeda. Indeks dan unique constraint wajib mencakup SKU per perusahaan, idempotency key, dokumen eksternal, lot-item, dan saldo komposit.

## 8. Aturan kalkulasi dan konsistensi stok

1. Konversi: `qty_base = qty_input × factor_to_base`; tolak faktor tidak positif, presisi berlebih yang tidak dapat direpresentasikan, dan konversi antar dimensi berbeda.
2. Kebutuhan bahan: `qty_component_base = qty_recipe_base × ordered_portions / recipe_yield`; lakukan pembulatan hanya pada presisi barang dan kebijakan rounding yang terdokumentasi.
3. Saldo on-hand berasal dari jumlah delta ledger; `available = on_hand − active_reservations`. Batch expired, karantina, atau nonaktif tidak masuk available.
4. FEFO: urutkan batch yang belum expired menurut expiry date menaik, kemudian received date/id sebagai tie-breaker; batch tanpa expiry ditempatkan sesuai kebijakan perusahaan.
5. Persaingan order: kunci baris balance/batch dalam urutan ID yang stabil, validasi saldo setelah lock, lalu tulis semua ledger/reservation sebelum commit. Deadlock/serializable conflict ditangani retry terbatas pada transaksi idempoten.
6. Jika satu komponen gagal dialokasikan, rollback seluruh order. Kesalahan mengembalikan kode `INSUFFICIENT_STOCK`, item, kebutuhan, available, dan gudang; jangan membocorkan data lintas lokasi.
7. Setiap write menerima request/correlation ID; retry klien harus idempoten. Audit actor berasal dari identitas terautentikasi, bukan nilai bebas request.

## 9. API target (REST, JSON)

Prefix `/api/v1`; autentikasi OAuth2/OIDC atau session perusahaan, TLS wajib di deployment. Endpoint mutasi memvalidasi permission, scope, version, idempotency, dan request ID.

| Endpoint | Fungsi |
|---|---|
| `GET/POST /items`, `GET/PATCH /items/{id}` | pencarian dan master barang |
| `GET/POST /suppliers`, `GET /suppliers/{id}/supply-history` | pemasok dan riwayat penerimaan |
| `POST /goods-receipts`, `POST /goods-receipts/{id}/post` | penerimaan draft dan posting |
| `POST /goods-issues`, `POST /stock-transfers` | barang keluar/transfer |
| `POST /stock-counts`, `POST /stock-counts/{id}/submit`, `POST /stock-counts/{id}/post` | opname dan adjustment |
| `GET /stock/balances`, `GET /stock/lots` | saldo dan batch dengan filter lokasi/item |
| `GET/POST /recipes`, `POST /recipes/{id}/versions/{version}/activate` | BOM dan versi resep |
| `POST /orders`, `POST /orders/{id}/confirm`, `POST /orders/{id}/cancel` | order POS dan konsumsi/release stok |
| `GET /reports/best-sellers`, `GET /reports/expiring` | laporan terfilter |
| `POST /reports/exports`, `GET /reports/exports/{id}` | buat dan cek job PDF/CSV |
| `GET /alerts`, `PATCH /alerts/{id}/acknowledge` | notifikasi stok/expired |

Gunakan DTO, bukan serialisasi entity JPA langsung. Kesalahan memakai format konsisten `{code, message, details, requestId}` dan status HTTP yang tepat (`400`, `401/403`, `404`, `409`, `422`). Pagination/filter wajib untuk daftar besar.

## 10. Kualitas layanan dan keamanan

- Konsistensi transaksi untuk posting; target tidak ada stok negatif atau konsumsi ganda walau ada order paralel/retry.
- Audit lengkap untuk perubahan master, approval, posting, reversal, role, dan ekspor.
- Enkripsi koneksi dan rahasia, hash password dengan algoritma adaptif bila password lokal digunakan, validasi input, proteksi CSRF untuk session browser, rate limit endpoint autentikasi/POS, dan redaksi data sensitif di log.
- Backup database terjadwal, point-in-time recovery, dan uji pemulihan; file ekspor memiliki ACL dan masa berlaku.
- Observability: log terstruktur dengan request ID, metrik posting/konflik/stok negatif ditolak/job ekspor, serta alert untuk kegagalan migrasi/notifikasi/reconciliation.
- Retensi audit dan dokumen ditetapkan sesuai kebijakan perusahaan/regulasi; data transaksi tidak dihapus hard-delete.

## 11. Kriteria penerimaan utama

1. Penerimaan 2 karton × faktor 24 pcs menambah saldo dasar 48 pcs dan menghasilkan satu receipt serta ledger yang dapat ditelusuri.
2. Penerimaan item tracked-lot tanpa lot/expired ditolak; dua batch dengan expiry berbeda tampil dan dialokasikan FEFO.
3. Posting barang keluar melebihi available ditolak; ledger dan balance tidak berubah.
4. Opname menghasilkan delta yang tepat; alasan wajib, approval threshold dipatuhi, dan posted count tak dapat diedit.
5. Konfirmasi menu 3 porsi dengan resep 120 g ayam/porsi mengonsumsi 360 g, aman terhadap retry key yang sama, dan memakai versi resep yang tercatat.
6. Bila satu komponen order kurang, semua alokasi komponen rollback; order tidak confirmed dan stok tidak berubah.
7. Alert minimum terbuka sekali ketika saldo melewati batas dan tertutup saat saldo pulih; peringatan expiry sesuai horizon dan zona waktu.
8. Laporan expired hanya mencakup lot yang sesuai filter/tanggal/saldo; laporan best-seller mengecualikan order batal dan menangani retur secara terdefinisi.
9. CSV dan PDF mencerminkan filter yang sama, menerapkan izin lokasi, serta CSV aman dari formula injection.
10. User tanpa permission atau di luar scope lokasi menerima `403` dan tidak dapat membaca maupun mengubah data melalui API langsung.

## 12. Tahapan implementasi yang disarankan

1. **Fondasi data:** company/lokasi, kategori, unit/conversion, item, supplier, RBAC, audit; migrasi dan constraint.
2. **Operasi stok:** receipt/issue/transfer, lot/expiry, ledger dan balance terkunci, opname/approval.
3. **Resep dan order:** versi BOM, alokasi FEFO, reservation, idempotency dan integrasi POS.
4. **Alert dan laporan:** job expired/minimum, query agregat, CSV/PDF, export job.
5. **Hardening:** concurrency/reconciliation, keamanan, backup/restore, observability dan uji penerimaan end-to-end.

Rancangan ini perlu dikonfirmasi terhadap aturan operasional perusahaan—khususnya kebijakan reservation vs pengurangan saat order dikonfirmasi, toleransi stok negatif, multi-gudang, serta aturan batch—sebelum dipakai sebagai kontrak implementasi produksi.

## 13. Spesifikasi kebutuhan fungsional

`FR` adalah kebutuhan fungsional yang dapat diturunkan menjadi backlog dan pengujian penerimaan. Semua operasi tulis mencatat actor, waktu, lokasi, request ID, dan alasan/referensi yang relevan.

| ID | Modul | Kebutuhan fungsional |
|---|---|---|
| FR-01 | Kategori dan barang | Admin/Manajer dapat membuat, melihat, mengubah, mengaktifkan/nonaktifkan kategori dan barang. SKU unik dalam perusahaan; barang menyimpan kategori, tipe, satuan dasar, reorder point, status tracking lot/expired. Barang yang direferensikan transaksi tidak dapat dihapus fisik. |
| FR-02 | Satuan dan konversi | Admin dapat mendefinisikan unit berdimensi dan faktor konversi positif ke satuan dasar. Sistem menolak konversi lintas dimensi, hasil presisi melampaui kebijakan, dan pengubahan faktor yang sudah dipakai transaksi historis; koreksi dilakukan dengan versi/konversi baru. |
| FR-03 | Supplier | Purchasing dapat mengelola profil supplier, kontak, status, dan item supplier. Pengguna berwenang dapat membaca riwayat pasokan yang bersumber dari penerimaan posted beserta tanggal, item, lot, dan kuantitas. |
| FR-04 | Goods In | Petugas membuat draft penerimaan dengan supplier, gudang/lokasi, referensi dokumen, baris barang, unit beli, kuantitas, lot dan expiry bila diwajibkan. Sistem mengonversi ke unit dasar. Posting berizin menambah saldo per lot dan menulis ledger secara atomik; dokumen posted tidak dapat diedit/hapus. |
| FR-05 | Goods Out | Petugas membuat pengeluaran dengan lokasi, alasan, barang, kuantitas dan referensi. Sistem memilih batch FEFO/FIFO, mengecek available stock, lalu menulis ledger negatif dan memperbarui saldo atomik. Stok tidak cukup menghasilkan konflik tanpa perubahan parsial. |
| FR-06 | Transfer | Petugas membuat transfer sumber-tujuan. Posting mengurangi dan menambah saldo item/lot secara atomik; bila status in-transit diaktifkan, penerimaan tujuan menyelesaikan transfer dan saldo transit ditampilkan terpisah. |
| FR-07 | Stock opname/adjustment | Petugas memulai sesi dengan snapshot/cut-off, mencatat hitung per barang/lokasi/lot dan alasan selisih. Sistem menghitung delta; melewati toleransi memerlukan approval oleh pengguna lain. Posting membuat ledger adjustment; sesi posted terkunci dan koreksi berikutnya memakai transaksi baru. |
| FR-08 | Stok & alert minimum | Pengguna sesuai scope dapat melihat on-hand, reserved, available, minimum, dan status per lokasi/lot. Posting yang mengubah available membuka satu alert aktif saat melewati threshold dan menutupnya setelah stok pulih. Notifikasi tidak menggandakan alert aktif. |
| FR-09 | Batch & expired | Penerimaan barang tracked-lot mensyaratkan lot dan tanggal expired sesuai kebijakan item. Sistem menyaring batch positif menurut horizon hari, mengeluarkan batch expired dari available, serta mendukung karantina/waste tercatat. |
| FR-10 | Resep/BOM | Supervisor membuat draft menu, versi resep, yield, dan komponen; sistem memvalidasi komponen aktif, unit kompatibel, kuantitas positif, serta tidak ada siklus sub-resep. Versi aktif yang sudah digunakan order tidak dapat ditimpa. |
| FR-11 | Order paket | Kasir/POS mengirim order dengan idempotency key. Saat konfirmasi sistem snapshot versi BOM, hitung kebutuhan, alokasikan lot dan reservation/issue semua komponen secara atomik. Kekurangan satu komponen menggagalkan seluruh konfirmasi. Retry key sama tidak menggandakan konsumsi. Pembatalan melepas reservation atau menghasilkan reversal. |
| FR-12 | Laporan | Pengguna berizin memfilter laporan terlaris dan expired menurut periode/lokasi/kategori/menu sesuai definisi pada Lampiran E. Hasil harus terpaginasikan dan konsisten dengan transaksi posted. |
| FR-13 | Ekspor | Pengguna dengan `REPORT_EXPORT` meminta CSV atau PDF dari filter laporan. Sistem mempertahankan scope akses, merekam pemilik/filter/waktu, menetralkan formula CSV, memberi status job untuk ekspor besar, dan membatasi masa unduh. |
| FR-14 | RBAC dan audit | Admin mengelola role/permission dan assignment scope. Sistem menerapkan deny-by-default di API dan UI serta mencatat perubahan master, approval, posting, pembatalan, role, dan ekspor. Pembuat transaksi tidak menyetujui transaksinya sendiri bila approval diwajibkan. |

## 14. Matriks hak akses

Legenda: **C** create/draft, **R** read, **U** update draft/master, **D** delete draft atau nonaktifkan (tidak menghapus transaksi posted), **A** approve/post, **E** export. Tanda `—` berarti tidak diberikan. Seluruh izin dibatasi scope perusahaan dan lokasi yang ditetapkan. Pemisahan tugas: user yang membuat adjustment tidak boleh menyetujui adjustment itu sendiri.

| Modul / aksi | Admin Sistem | Manajer Inventaris/Operasional | Kepala Gudang | Staff Gudang | Purchasing | Supervisor Dapur | Kasir/POS | Auditor/Viewer |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Barang, kategori, satuan (CRUD) | CRUD | CRU | R | R | R | R | — | R |
| Supplier dan item supplier (CRUD) | CRUD | CRUD | R | R | CRUD | R | — | R |
| Penerimaan barang (draft/update) | CRUD | CRUD | CRUD | CRU | CRU | — | — | R |
| Posting penerimaan | — | A | A | — | — | — | — | R |
| Pengeluaran/transfer (draft/update) | — | CRU | CRUD | CRU | — | CRU | — | R |
| Posting pengeluaran/transfer | — | A | A | — | — | — | — | R |
| Opname (buat/isi draft) | — | CRU | CRUD | CRU | — | — | — | R |
| Approve/post adjustment | — | A | A* | — | — | — | — | R |
| Resep/BOM (CRUD/aktifkan) | — | CRU | R | — | — | CRUD | — | R |
| Order menu (buat/ubah draft) | — | R | — | — | — | R | CRU | R |
| Konfirmasi/batalkan order | — | — | — | — | — | A** | A** | R |
| Saldo, ledger, lot, alert | R | R | R | R | R terbatas | R | R menu available | R |
| Laporan (lihat) | R | R | R | R terbatas | R terbatas | R terbatas | — | R |
| Ekspor laporan | E | E | E terbatas | — | E terbatas | E terbatas | — | E jika diberikan |
| User/role/permission | CRUD | R terbatas | — | — | — | — | — | R audit terbatas |

`*` hanya di scope gudangnya dan bukan transaksi yang dibuatnya. `**` konfirmasi order adalah aksi operasional yang memicu stok, bukan approval finansial; role permission dapat dibatasi berdasarkan kanal/lokasi. Matriks adalah baseline: implementasi harus menyimpan permission granular, bukan hanya nama role. `D` tidak berlaku pada ledger dan dokumen posted; gunakan reversal.

## 15. Rancangan basis data dan ERD

ERD ringkas (FK ditunjukkan oleh panah):

```mermaid
erDiagram
  COMPANY ||--o{ WAREHOUSE : owns
  WAREHOUSE ||--o{ STOCK_LOCATION : contains
  ITEM_CATEGORY ||--o{ ITEM : groups
  UNIT ||--o{ ITEM : base_unit
  ITEM ||--o{ LOT : tracked_as
  ITEM ||--o{ RECIPE_COMPONENT : component
  MENU_ITEM ||--o{ RECIPE_VERSION : has_versions
  RECIPE_VERSION ||--o{ RECIPE_COMPONENT : contains
  RECIPE_VERSION ||--o{ ORDER_CONSUMPTION : snapshot
  SUPPLIER ||--o{ GOODS_RECEIPT : supplies
  GOODS_RECEIPT ||--|{ GOODS_RECEIPT_LINE : contains
  GOODS_RECEIPT_LINE }o--|| ITEM : receives
  GOODS_RECEIPT_LINE }o--o| LOT : creates_or_uses
  ITEM ||--o{ STOCK_BALANCE : balance
  STOCK_LOCATION ||--o{ STOCK_BALANCE : located_at
  LOT ||--o{ STOCK_BALANCE : batch_balance
  STOCK_LEDGER }o--|| ITEM : moves
  STOCK_LEDGER }o--|| STOCK_LOCATION : at
  STOCK_LEDGER }o--o| LOT : from_batch
  ORDER_HEADER ||--|{ ORDER_LINE : contains
  ORDER_LINE }o--|| MENU_ITEM : sells
  ORDER_LINE ||--o{ ORDER_CONSUMPTION : consumes
  ORDER_CONSUMPTION }o--|| ITEM : component
  ORDER_CONSUMPTION }o--o| LOT : allocated_batch
  STOCK_RESERVATION }o--|| ORDER_LINE : reserves_for
  STOCK_RESERVATION }o--|| ITEM : reserves
  STOCK_RESERVATION }o--o| LOT : reserves_batch
```

Keterangan relasi penting:

- `MENU_ITEM 1:N RECIPE_VERSION`; setiap versi aktif mempunyai `RECIPE_COMPONENT` 1:N. Komponen menunjuk `ITEM` atau sub-resep, dengan tepat satu target terisi; siklus dicegah pada validasi layanan.
- `ITEM 1:N LOT`; lot memiliki `expiry_date` opsional hanya bila item tidak mewajibkan expiry. `STOCK_BALANCE` unik untuk kombinasi item, lokasi, lot (lot null ditangani dengan constraint yang sesuai PostgreSQL).
- `STOCK_LEDGER` menghubungkan item + lokasi + lot opsional ke sumber transaksi. Ledger append-only; setiap GOODS receipt, goods issue, adjustment, transfer, waste, order consumption atau reversal menghasilkan satu atau lebih baris ledger.
- `ORDER_LINE` menyimpan menu dan kuantitas yang dijual. `ORDER_CONSUMPTION` menyimpan snapshot versi resep, item komponen, lot teralokasi, kuantitas dasar, dan sumber ledger. Ini mempertahankan jejak dari menu → BOM → batch → mutasi stok.
- `STOCK_RESERVATION` menghubungkan order line ke item/lokasi/lot; status aktif mengurangi available, status consumed mengubahnya menjadi ledger issue, status released tidak lagi mengurangi available.

| Tabel | Atribut utama (selain `id`, timestamp dan audit standar) | Relasi/constraint utama |
|---|---|---|
| `companies` | `name`, `timezone`, `active` | akar data tenant |
| `warehouses` | `company_id`, `code`, `name`, `active` | FK company; unique company+code |
| `stock_locations` | `warehouse_id`, `code`, `name`, `active` | FK warehouse; unique warehouse+code |
| `item_categories` | `company_id`, `parent_id`, `code`, `name` | parent self-FK |
| `units`, `unit_conversions` | `code`, `dimension`; `from_unit_id`, `to_base_factor`, `version` | faktor > 0; dimensi sama |
| `items` | `sku`, `name`, `category_id`, `base_unit_id`, `item_type`, `reorder_point`, `track_lot`, `track_expiry`, `active` | unique company+SKU; FK category/unit |
| `suppliers`, `supplier_items` | supplier code/name/contact/status; item, supplier SKU, purchase unit, lead time, MOQ | supplier-item unique; riwayat dari receipt posted |
| `goods_receipts`, `goods_receipt_lines` | supplier, warehouse, document ref, status; item, lot, qty entered/base, unit factor, expiry | header-line 1:N; idempotent external ref opsional |
| `goods_issues`, `goods_issue_lines` | location, reason, source ref; item, lot, qty base | header-line 1:N |
| `lots` | `item_id`, `lot_code`, `received_at`, `expiry_date`, supplier | FK item/supplier; unique item+lot_code sesuai supplier policy |
| `stock_ledger` | item, location, lot, `quantity_delta`, `movement_type`, `source_type`, `source_id`, `occurred_at` | append-only; FK item/location/lot; indeks item+location+time dan lot |
| `stock_balances` | item, location, lot, `on_hand`, `reserved`, `version` | unique item+location+lot; on_hand/reserved >= 0 |
| `menu_items`, `recipe_versions`, `recipe_components` | menu code/name; version, yield, effective dates, status; item/subrecipe, qty, unit | menu-version 1:N; version-component 1:N; unique menu+version |
| `order_headers`, `order_lines` | POS ref, idempotency key, status, location; menu, qty, price optional | unique company+idempotency key; header-line 1:N |
| `stock_reservations`, `order_consumptions` | order line, item, location, lot, qty, status; recipe version, ledger id | reservation idempotent per line/item/lot; consumption FK to line/version/item/lot/ledger |
| `stock_counts`, `stock_count_lines` | location, cutoff, status; item/lot, snapshot, actual, delta, reason, approval | session-line 1:N; posted line immutable |
| `stock_alerts`, `audit_logs`, `report_export_jobs` | alert target/state; actor/action/entity; requester/filter/format/status/file expiry | alert dedupe key; audit append-only; export scoped to requester |

## 16. Logika bisnis dan pseudocode

### 16.1 Konfirmasi order menu/BOM atomik

```text
confirmOrder(orderId, idempotencyKey, actor):
  BEGIN TRANSACTION
  order = SELECT order FOR UPDATE
  if order.idempotencyKey != idempotencyKey: reject 409
  if order already CONFIRMED with same key: return prior result (no new stock movement)
  require permission ORDER_CONFIRM and location scope
  require order status DRAFT

  requirements = aggregate component quantities across order lines:
    for each line:
      version = recipe version effective for line/menu at confirmation time
      persist version snapshot on line/consumption
      for each leaf component in recursive BOM:
        qtyBase = component.qty × line.portions / recipe.yield
        convert using validated versioned unit factor
        requirements[item, location] += qtyBase
  reject cyclic or inactive recipe/component; reject non-positive quantities

  sort all item/location/balance keys by stable ID
  SELECT matching stock_balances and eligible lots FOR UPDATE in that order
  for each requirement:
    eligibleLots = positive, non-expired, non-quarantined lots sorted FEFO
                   (expiry ASC, received_at ASC, lot_id ASC)
    if item has no expiry tracking, sort FIFO (received_at ASC, lot_id ASC)
    available = sum(on_hand - active_reserved) for eligibleLots
    if available < required:
      ROLLBACK
      return 409 INSUFFICIENT_STOCK with item, required, available, location
    allocate required across eligibleLots in order

  for each allocation:
    if policy is RESERVE_ON_CONFIRM:
      insert ACTIVE reservation (unique idempotency/line/item/lot)
      increment balance.reserved
    else if policy is ISSUE_ON_CONFIRM:
      insert ORDER_CONSUMPTION snapshot
      insert negative ORDER_CONSUMPTION stock_ledger row
      decrement balance.on_hand
  mark order CONFIRMED; save idempotency result and audit event
  enqueue alert/replenishment recalculation in transactional outbox
  COMMIT
  return confirmed order and allocations
```

Semua validasi dan alokasi wajib selesai sebelum commit; exception, deadlock yang tidak berhasil di-retry, atau kekurangan satu bahan harus membatalkan seluruh perubahan. Saat fulfillment, reservation dikurangi dan ledger negatif ditulis dalam transaksi yang sama. Saat pembatalan, reservation dilepas atau issue dibalik dengan ledger reversal yang merujuk transaksi asal. Reversal tidak menghapus ledger historis.

### 16.2 Pemicu alert stok minimum

```text
onStockAffectingCommit(item, location):
  onHand = sum(posted stock_ledger.quantity_delta) or trusted locked balance
  reserved = sum(ACTIVE reservations for item/location)
  available = onHand - reserved
  threshold = configured reorder_point(item, location)

  BEGIN TRANSACTION
  alert = SELECT active LOW_STOCK alert for item/location FOR UPDATE
  if available <= threshold and alert does not exist:
    insert LOW_STOCK alert with available, threshold, triggered_at
    insert notification_outbox event with dedupe key item/location/alert-cycle
  else if available <= threshold and alert exists:
    update latest available and last_evaluated_at (do not create duplicate)
  else if available > threshold and alert exists:
    close alert with resolved_at and recovery balance
  enqueue replenishment recommendation recalculation
  COMMIT

dispatcher:
  read unsent outbox events; send enabled channels; mark sent
  retry transient failure with backoff; dedupe by event key
```

Pemicu dijalankan setelah receipt, issue, transfer, adjustment, reservation, fulfillment, release, dan reversal berhasil. Alert expired diproses job terjadwal per zona waktu perusahaan: cari lot `expiry_date` dalam horizon aktif dengan saldo positif, upsert alert berdasarkan lot+horizon-cycle, dan tutup saat saldo habis/lot dikarantina atau horizon berlalu. Notifikasi email gagal tidak membatalkan posting stok.

## 17. Rancangan laporan dan ekspor

### 17.1 Laporan barang terlaris / pemakaian tertinggi

- **Filter:** tanggal mulai/akhir (inklusif dalam zona waktu perusahaan), lokasi/gudang, kategori, SKU/nama, menu, kanal POS, status order (hanya fulfilled/posted secara default), serta pilihan metrik `menu terjual` atau `bahan dikonsumsi`.
- **Kolom metrik menu:** peringkat, SKU/kode menu, nama menu, kategori, kuantitas porsi terjual, jumlah order, retur/pembatalan terpisah, net sold, periode, lokasi.
- **Kolom metrik bahan:** peringkat, SKU bahan, nama bahan, kategori, kuantitas dasar dikonsumsi dari `ORDER_CONSUMPTION`, satuan dasar, jumlah menu/order pemicu opsional, lokasi, periode.
- **Definisi:** menu terlaris diurutkan dari net sold (porsi fulfilled dikurangi retur yang diposting); bahan terpakai dihitung dari ledger order consumption posted, bukan penerimaan, waste, atau adjustment. Nilai biaya hanya ditampilkan setelah metode valuasi disepakati.
- **Urutan default:** kuantitas net menurun, kemudian SKU menaik sebagai tie-breaker. Hasil kosong tetap mengembalikan header dan filter.

### 17.2 Laporan barang mendekati kedaluwarsa

- **Filter:** lokasi/gudang, kategori, SKU/nama, rentang horizon hari (misal 1/7/14/30 atau nilai custom), tanggal snapshot, status (akan expired / sudah expired / karantina), supplier, dan opsi hanya saldo positif.
- **Kolom:** SKU, nama barang, kategori, gudang, bin/lokasi, kode lot, supplier, tanggal diterima, tanggal kedaluwarsa, sisa hari, saldo lot, satuan dasar, status lot, nilai estimasi opsional, tindakan/alert.
- **Definisi:** sisa hari dihitung dari tanggal lokal perusahaan; upcoming mencakup hari ini sampai tanggal snapshot + horizon, expired dipisahkan. Default hanya lot dengan saldo positif dan status selain karantina, dengan filter agar karantina dapat ditinjau terpisah.
- **Urutan default:** tanggal expired terdekat, lokasi, SKU, kode lot.

### 17.3 Alur ekspor CSV/PDF

1. User memilih laporan, filter, kolom opsional, format dan cakupan lokasi. Server memvalidasi permission `REPORT_READ` dan `REPORT_EXPORT` serta menormalisasi tanggal/filter.
2. Server menjalankan query dengan definisi/filter yang sama dengan layar. Untuk data besar, buat `report_export_jobs` berstatus `QUEUED`; worker mengambil snapshot/filter, menghasilkan file, dan mengubah status ke `READY` atau `FAILED`.
3. CSV: UTF-8 (BOM opsional untuk kompatibilitas spreadsheet), header konsisten, tanggal ISO (`YYYY-MM-DD`), angka decimal tanpa pemisah ambigu, escaping delimiter/quote/newline. Netralisasi sel yang diawali `=`, `+`, `-`, `@`, tab atau carriage return agar tidak dieksekusi spreadsheet.
4. PDF: judul, waktu dan zona waktu pembuatan, parameter filter, cakupan lokasi, nomor halaman, serta tabel dengan header berulang. Nilai yang terlalu panjang dibungkus; laporan besar memakai pagination.
5. Server menyimpan format, filter, pemilik, waktu pembuatan, checksum opsional, status, dan waktu kedaluwarsa file. Unduh memeriksa ulang identitas dan scope pemilik/permission; link tidak bersifat publik. File kadaluarsa dihapus sesuai kebijakan retensi.
6. Kegagalan query/render menyimpan pesan aman dan request ID; worker dapat retry secara idempoten. Ekspor tidak mengubah transaksi inventaris dan seluruh permintaan dicatat pada audit log.
