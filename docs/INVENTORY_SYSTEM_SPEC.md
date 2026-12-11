# Spesifikasi Lapangan Sistem Inventaris dan Stock Opname F&B

Dokumen ini mencatat field yang digunakan spreadsheet/form operasional. Rancangan sistem lengkap, hak akses, dan pemetaan implementasi ada di [`BLUEPRINT_SISTEM_INVENTARIS_FNB.md`](BLUEPRINT_SISTEM_INVENTARIS_FNB.md).

## 1. Tujuan

Mengganti pencatatan stock opname harian dengan database relasional MySQL/MariaDB bernama `db_inventory_opname`. Sistem mencatat penerimaan, penjualan menu satuan dan paket melalui BOM, pemakaian non-resep, mutasi, waste, dan stok fisik. Sistem ini diberlakukan untuk satu outlet; skema tidak menggunakan tabel cabang atau field `cabang_id`.

## 2. Master data

1. **`master_uom`**: `uom_id`, `nama_uom` unik. Satuan yang digunakan antara lain `Pcs`, `Pack`, `Donatsu`, `Sak`, `Liter`, `Gr`, `Jerigen`, `Kg`, `Kaleng`, `Galon`, dan `Ml`.
2. **`master_bahan`**: `bahan_id`, `sku`, `nama_bahan`, `kategori`, `kelompok_bahan`, `uom_beli_id`, `uom_stok_id`, `base_unit`, `conversion_unit`, `konversi_beli_ke_stok`, `faktor_yield_resep`, saldo dan stok minimum, harga beli/jual, status perishability, status aktif, serta timestamp.
   - `kelompok_bahan`: `BAHAN_RESEP` (pemakaian dari penjualan menu) atau `NON_RESEP` (pemakaian manual).
   - `konversi_beli_ke_stok` adalah jumlah UOM stok untuk satu UOM beli. Contoh: satu `Donatsu` ayam berisi 48 `Pcs`.
   - `faktor_yield_resep` membagi total takaran resep menjadi UOM stok, misalnya sambal 30, jukut 50, ati ampela 100, tahu 6.
3. **`master_produk_jual`**: `id`, `product_code`, `product_name`, `tipe_menu` (`SATUAN` atau `PAKET`), `harga_jual`, status aktif, timestamp.
4. **`master_resep`**: `resep_id`, referensi menu/resep, `product_code`, `bahan_id`, dan `qty_pakai` untuk satu porsi produk.

## 3. Transaksi

1. **`transaksi_penjualan`** mencatat `tanggal`, `channel`, `product_code`, dan `qty_terjual`. Nilai channel: `Dine In 1`, `TA 1`, `Dine In 2`, `TA 2`.
2. **`transaksi_barang_masuk`** mencatat `tanggal`, `bahan_id`, `qty_masuk`, `uom_id`, keterangan, dan waktu catat.
3. **`transaksi_mutasi_keluar`** mencatat `tanggal`, `bahan_id`, `jenis_transaksi`, `qty`, `uom_id`, dan catatan. Jenis: `MUTASI_MASUK`, `MUTASI_KELUAR`, `PEMAKAIAN_NON_RESEP`, `WASTE`.
4. **`stock_opname_harian`** menyimpan satu snapshot per `(tanggal, bahan_id)`: `beginning_stock`, `stock_in`, `sold_atau_out`, `mutasi_net`, `system_stock`, `actual_stock`, `variance_qty`, `is_counted`, dan catatan selisih. Kuantitas memakai UOM stok. `actual_stock` dan `variance_qty` tetap NULL sampai hitungan fisik dimasukkan.

## 4. Rumus

Semua input transaksi dikonversi ke `master_bahan.uom_stok_id` sebelum perhitungan.

1. **Beginning**: `actual_stock` pada tanggal sebelumnya untuk bahan yang sama; gunakan `0` bila belum pernah dihitung.
2. **Stock In**: `SUM(qty_masuk × konversi_beli_ke_stok)`.
3. **Sold**, untuk `BAHAN_RESEP`: `SUM(qty_terjual × qty_pakai) / faktor_yield_resep`. Penjumlahan mencakup menu satuan/paket dan semua channel.
4. **Out**, untuk pemakaian non-resep: `SUM(qty)` dengan jenis `MUTASI_KELUAR`, `PEMAKAIAN_NON_RESEP`, atau `WASTE`. Out manual untuk bahan resep juga mengurangi stok.
5. **Mutasi Net**: jumlah `MUTASI_MASUK`. `MUTASI_KELUAR` dikurangi satu kali pada `sold_atau_out` agar tidak terhitung dua kali.
6. **System Stock**: `Beginning + Stock In - Sold/Out + Mutasi Net`.
7. **Variance**: `Actual Stock - System Stock`. Negatif menandakan kekurangan; positif menandakan kelebihan.

## 5. Penutupan harian

Penjualan, penerimaan, dan mutasi dicatat dengan tanggal transaksi. Sistem menghitung ulang ringkasan tanpa menimpa `actual_stock` yang telah dimasukkan. Setelah input fisik, sistem menghitung variance dan menyimpan catatan selisih. Koreksi transaksi yang telah diposting dicatat sebagai transaksi koreksi/reversal agar riwayat tetap tersedia.
