-- ==========================================================
-- DATABASE: db_inventory_opname
-- TARGET  : MySQL / MariaDB (XAMPP)
-- ==========================================================

CREATE DATABASE IF NOT EXISTS `db_inventory_opname`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `db_inventory_opname`;

-- ----------------------------------------------------------
-- 1. TABEL MASTER
-- ----------------------------------------------------------

CREATE TABLE `master_uom` (
  `uom_id` INT AUTO_INCREMENT PRIMARY KEY,
  `nama_uom` VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE `master_bahan` (
  `bahan_id` INT AUTO_INCREMENT PRIMARY KEY,
  `sku` VARCHAR(40) NOT NULL UNIQUE,
  `nama_bahan` VARCHAR(100) NOT NULL UNIQUE,
  `kategori` VARCHAR(30) NOT NULL DEFAULT 'RAW_MATERIAL',
  `kelompok_bahan` ENUM('BAHAN_RESEP', 'NON_RESEP') NOT NULL DEFAULT 'BAHAN_RESEP',
  `uom_beli_id` INT NOT NULL,
  `uom_stok_id` INT NOT NULL,
  `base_unit` VARCHAR(20) NOT NULL,
  `conversion_unit` VARCHAR(20) NOT NULL,
  `konversi_beli_ke_stok` DECIMAL(12,4) NOT NULL DEFAULT 1.0000 COMMENT 'Pengali dari satuan masuk ke satuan stok',
  `faktor_yield_resep` DECIMAL(12,4) NOT NULL DEFAULT 1.0000 COMMENT 'Pembagi total takaran resep ke satuan stok',
  `current_stock` DECIMAL(14,3) NOT NULL DEFAULT 0,
  `min_stock` DECIMAL(14,3) NOT NULL DEFAULT 0,
  `harga_beli` DECIMAL(14,2) NOT NULL DEFAULT 0,
  `harga_jual` DECIMAL(14,2) NOT NULL DEFAULT 0,
  `is_perishable` TINYINT(1) NOT NULL DEFAULT 0,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT `fk_bahan_uom_beli` FOREIGN KEY (`uom_beli_id`) REFERENCES `master_uom`(`uom_id`),
  CONSTRAINT `fk_bahan_uom_stok` FOREIGN KEY (`uom_stok_id`) REFERENCES `master_uom`(`uom_id`),
  CONSTRAINT `chk_bahan_konversi` CHECK (`konversi_beli_ke_stok` > 0),
  CONSTRAINT `chk_bahan_yield` CHECK (`faktor_yield_resep` > 0)
) ENGINE=InnoDB;

CREATE TABLE `master_produk_jual` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `product_code` VARCHAR(20) NOT NULL UNIQUE,
  `product_name` VARCHAR(150) NOT NULL,
  `tipe_menu` ENUM('SATUAN', 'PAKET') NOT NULL DEFAULT 'SATUAN',
  `harga_jual` DECIMAL(14,2) NOT NULL DEFAULT 0,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- Tabel Bill of Materials (BOM) / Resep untuk Menu Satuan & Menu Paket
CREATE TABLE `master_resep` (
  `resep_id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `recipe_id` BIGINT NULL,
  `product_code` VARCHAR(20) NOT NULL,
  `bahan_id` INT NOT NULL,
  `qty_pakai` DECIMAL(14,4) NOT NULL COMMENT 'Takaran bahan per 1 porsi menu terjual',
  UNIQUE KEY `uk_produk_bahan` (`product_code`, `bahan_id`),
  UNIQUE KEY `uk_recipe_bahan` (`recipe_id`, `bahan_id`),
  CONSTRAINT `fk_resep_package` FOREIGN KEY (`recipe_id`) REFERENCES `master_produk_jual`(`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_resep_produk` FOREIGN KEY (`product_code`) REFERENCES `master_produk_jual`(`product_code`) ON DELETE CASCADE,
  CONSTRAINT `fk_resep_bahan` FOREIGN KEY (`bahan_id`) REFERENCES `master_bahan`(`bahan_id`) ON DELETE RESTRICT,
  CONSTRAINT `chk_resep_qty` CHECK (`qty_pakai` > 0)
) ENGINE=InnoDB;

CREATE TABLE `suppliers` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `name` VARCHAR(80) NOT NULL UNIQUE,
  `contact_name` VARCHAR(100) NULL,
  `phone` VARCHAR(40) NULL,
  `email` VARCHAR(160) NULL,
  `lead_time_days` INT NOT NULL DEFAULT 0,
  `active` TINYINT(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB;

-- Saldo operasional yang dipakai aplikasi Spring Boot dan tabel batch/FEFO.
-- Master field lapangan tetap disimpan pada master_bahan dan transaksi_*.
CREATE TABLE `items` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `sku` VARCHAR(40) NOT NULL UNIQUE,
  `name` VARCHAR(80) NOT NULL UNIQUE,
  `category` VARCHAR(30) NOT NULL,
  `base_unit` VARCHAR(20) NOT NULL,
  `conversion_unit` VARCHAR(20) NOT NULL,
  `conversion_factor` DECIMAL(14,3) NOT NULL,
  `current_stock` DECIMAL(14,3) NOT NULL DEFAULT 0,
  `min_stock` DECIMAL(14,3) NOT NULL DEFAULT 0,
  `is_perishable` TINYINT(1) NOT NULL DEFAULT 0,
  `active` TINYINT(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB;

CREATE TABLE `roles` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `role_name` VARCHAR(40) NOT NULL UNIQUE,
  `description` VARCHAR(160) NULL
) ENGINE=InnoDB;

CREATE TABLE `users` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `username` VARCHAR(80) NOT NULL UNIQUE,
  `password_hash` VARCHAR(100) NOT NULL,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB;

CREATE TABLE `user_roles` (
  `user_id` BIGINT NOT NULL,
  `role_id` BIGINT NOT NULL,
  PRIMARY KEY (`user_id`, `role_id`),
  FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`role_id`) REFERENCES `roles`(`id`)
) ENGINE=InnoDB;

CREATE TABLE `permissions` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `permission_code` VARCHAR(60) NOT NULL UNIQUE,
  `description` VARCHAR(160) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE `role_permissions` (
  `role_id` BIGINT NOT NULL,
  `permission_id` BIGINT NOT NULL,
  PRIMARY KEY (`role_id`, `permission_id`),
  FOREIGN KEY (`role_id`) REFERENCES `roles`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`permission_id`) REFERENCES `permissions`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE `user_permissions` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `user_id` BIGINT NOT NULL,
  `permission_id` BIGINT NOT NULL,
  `decision` ENUM('ALLOW', 'DENY') NOT NULL,
  UNIQUE KEY `uq_user_permission` (`user_id`, `permission_id`),
  FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`permission_id`) REFERENCES `permissions`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB;

INSERT INTO `roles` (`role_name`, `description`) VALUES
('ROLE_SYSTEM_OWNER', 'Admin / System Owner'),
('ROLE_PURCHASING', 'Purchasing / Purchaser'),
('ROLE_MANAGER', 'Manager / Operasional');

-- Password awal seluruh akun demo: Halo123. Ganti setelah login pertama.
INSERT INTO `users` (`username`, `password_hash`, `enabled`) VALUES
('owner', '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', 1),
('purchasing', '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', 1),
('manager', '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', 1);

INSERT INTO `user_roles` (`user_id`, `role_id`)
SELECT u.id, r.id FROM users u JOIN roles r ON r.role_name = 'ROLE_SYSTEM_OWNER' WHERE u.username = 'owner';
INSERT INTO `user_roles` (`user_id`, `role_id`)
SELECT u.id, r.id FROM users u JOIN roles r ON r.role_name = 'ROLE_PURCHASING' WHERE u.username = 'purchasing';
INSERT INTO `user_roles` (`user_id`, `role_id`)
SELECT u.id, r.id FROM users u JOIN roles r ON r.role_name = 'ROLE_MANAGER' WHERE u.username = 'manager';

CREATE TABLE `purchase_orders` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `order_number` VARCHAR(40) NOT NULL UNIQUE,
  `supplier_id` BIGINT NOT NULL,
  `status` ENUM('DRAFT', 'ORDERED', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED') NOT NULL DEFAULT 'DRAFT',
  `notes` VARCHAR(255) NULL,
  `created_by` BIGINT NOT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`supplier_id`) REFERENCES `suppliers`(`id`),
  FOREIGN KEY (`created_by`) REFERENCES `users`(`id`)
) ENGINE=InnoDB;

INSERT INTO `suppliers` (`name`, `contact_name`, `phone`, `email`, `lead_time_days`, `active`) VALUES
('Segar Jaya Foods', 'Budi Santoso', '081200000101', 'sales@segarjaya.example', 1, 1),
('Beras Nusantara', 'Siti Rahma', '081200000102', 'order@berasnusantara.example', 2, 1),
('Kemasan Prima', 'Andi Wijaya', '081200000103', 'halo@kemasanprima.example', 4, 1);

INSERT INTO `permissions` (`permission_code`, `description`) VALUES
('DASHBOARD_READ','Melihat dashboard dan ringkasan'),
('USER_MANAGE','Membuat, mengubah, dan menonaktifkan akun serta hak akses'),
('SYSTEM_CONFIG','Mengubah konfigurasi sistem'),
('BACKUP_RESTORE','Membuat dan memulihkan backup'),
('REPORT_READ','Melihat laporan'),
('PRODUCT_READ','Melihat daftar produk/bahan dan resep'),
('PRODUCT_MANAGE','Membuat atau mengubah master produk, bahan, dan resep'),
('STOCK_READ','Melihat saldo stok saat ini'),
('STOCK_IN','Mencatat penerimaan barang masuk'),
('PURCHASE_ORDER_MANAGE','Membuat dan mengelola purchase order'),
('STOCK_OUT','Mencatat barang keluar dan pemakaian'),
('STOCK_HISTORY_READ','Melihat riwayat barang masuk dan keluar'),
('STOCK_OPNAME_MANAGE','Menginput dan menghitung stock opname'),
('STOCK_OPNAME_REPORT','Melihat laporan selisih, waste, dan shrinkage'),
('DAILY_REPORT_READ','Melihat rekap harian, mingguan, dan bulanan'),
('SUPPLIER_READ','Melihat daftar supplier'),
('SUPPLIER_MANAGE','Mengubah master supplier'),
('ALERT_MANAGE','Melihat dan memperbarui alert inventaris');
INSERT INTO `role_permissions` (`role_id`, `permission_id`)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.role_name = 'ROLE_SYSTEM_OWNER';
INSERT INTO `role_permissions` (`role_id`, `permission_id`)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_code IN
('DASHBOARD_READ','PRODUCT_READ','STOCK_READ','STOCK_IN','PURCHASE_ORDER_MANAGE','STOCK_HISTORY_READ','SUPPLIER_READ')
WHERE r.role_name = 'ROLE_PURCHASING';
INSERT INTO `role_permissions` (`role_id`, `permission_id`)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_code IN
('DASHBOARD_READ','PRODUCT_READ','STOCK_READ','STOCK_OUT','STOCK_HISTORY_READ','STOCK_OPNAME_MANAGE','STOCK_OPNAME_REPORT','DAILY_REPORT_READ','REPORT_READ','ALERT_MANAGE')
WHERE r.role_name = 'ROLE_MANAGER';

CREATE TABLE `purchase_order_lines` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `purchase_order_id` BIGINT NOT NULL,
  `item_id` BIGINT NOT NULL,
  `quantity` DECIMAL(14,3) NOT NULL,
  `unit_price` DECIMAL(14,2) NOT NULL DEFAULT 0,
  `received_quantity` DECIMAL(14,3) NOT NULL DEFAULT 0,
  CHECK (`quantity` > 0 AND `received_quantity` >= 0),
  FOREIGN KEY (`purchase_order_id`) REFERENCES `purchase_orders`(`id`),
  FOREIGN KEY (`item_id`) REFERENCES `items`(`id`)
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- 2. TABEL TRANSAKSI HARIAN
-- ----------------------------------------------------------

CREATE TABLE `transaksi_penjualan` (
  `penjualan_id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `tanggal` DATE NOT NULL,
  `channel` ENUM('Dine In 1', 'TA 1', 'Dine In 2', 'TA 2') NOT NULL DEFAULT 'Dine In 1',
  `product_code` VARCHAR(20) NOT NULL,
  `qty_terjual` INT NOT NULL DEFAULT 0,
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  INDEX `idx_jual_tgl` (`tanggal`),
  CONSTRAINT `fk_jual_produk` FOREIGN KEY (`product_code`) REFERENCES `master_produk_jual`(`product_code`)
) ENGINE=InnoDB;

CREATE TABLE `transaksi_barang_masuk` (
  `barang_in_id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `tanggal` DATE NOT NULL,
  `bahan_id` INT NOT NULL,
  `qty_masuk` DECIMAL(12,4) NOT NULL DEFAULT 0.0000,
  `uom_id` INT NOT NULL,
  `supplier_id` BIGINT NULL,
  `purchase_order_line_id` BIGINT NULL,
  `konversi_beli_snapshot` DECIMAL(12,4) NULL,
  `batch_number` VARCHAR(80) NULL,
  `harga_beli` DECIMAL(14,2) NOT NULL DEFAULT 0,
  `keterangan` VARCHAR(255) NULL,
  `created_by` BIGINT NULL,
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  INDEX `idx_in_tgl` (`tanggal`),
  CONSTRAINT `fk_in_bahan` FOREIGN KEY (`bahan_id`) REFERENCES `master_bahan`(`bahan_id`),
  CONSTRAINT `fk_in_uom` FOREIGN KEY (`uom_id`) REFERENCES `master_uom`(`uom_id`),
  CONSTRAINT `fk_in_supplier` FOREIGN KEY (`supplier_id`) REFERENCES `suppliers`(`id`),
  CONSTRAINT `fk_in_po_line` FOREIGN KEY (`purchase_order_line_id`) REFERENCES `purchase_order_lines`(`id`),
  CONSTRAINT `fk_in_user` FOREIGN KEY (`created_by`) REFERENCES `users`(`id`),
  CONSTRAINT `chk_in_konversi` CHECK (`konversi_beli_snapshot` IS NULL OR `konversi_beli_snapshot` > 0)
) ENGINE=InnoDB;

CREATE TABLE `transaksi_mutasi_keluar` (
  `mutasi_id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `tanggal` DATE NOT NULL,
  `bahan_id` INT NOT NULL,
  `jenis_transaksi` ENUM('MUTASI_MASUK', 'MUTASI_KELUAR', 'PEMAKAIAN_NON_RESEP', 'WASTE') NOT NULL,
  `qty` DECIMAL(12,4) NOT NULL DEFAULT 0.0000,
  `uom_id` INT NOT NULL,
  `catatan` VARCHAR(255) NULL,
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  INDEX `idx_mutasi_tgl` (`tanggal`),
  CONSTRAINT `fk_mutasi_bahan` FOREIGN KEY (`bahan_id`) REFERENCES `master_bahan`(`bahan_id`),
  CONSTRAINT `fk_mutasi_uom` FOREIGN KEY (`uom_id`) REFERENCES `master_uom`(`uom_id`)
) ENGINE=InnoDB;

CREATE TABLE `stock_opname_harian` (
  `opname_id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `tanggal` DATE NOT NULL,
  `bahan_id` INT NOT NULL,
  `beginning_stock` DECIMAL(14,4) NOT NULL DEFAULT 0.0000,
  `stock_in` DECIMAL(14,4) NOT NULL DEFAULT 0.0000,
  `sold_atau_out` DECIMAL(14,4) NOT NULL DEFAULT 0.0000,
  `mutasi_net` DECIMAL(14,4) NOT NULL DEFAULT 0.0000,
  `system_stock` DECIMAL(14,4) NOT NULL DEFAULT 0.0000,
  `actual_stock` DECIMAL(14,4) NULL,
  `variance_qty` DECIMAL(14,4) NULL COMMENT 'Actual Stock - System Stock',
  `is_counted` TINYINT(1) NOT NULL DEFAULT 0,
  `counted_by` BIGINT NULL,
  `catatan_selisih` VARCHAR(255) NULL,
  `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_opname_harian` (`tanggal`, `bahan_id`),
  CONSTRAINT `fk_opname_bahan` FOREIGN KEY (`bahan_id`) REFERENCES `master_bahan`(`bahan_id`),
  CONSTRAINT `fk_opname_user` FOREIGN KEY (`counted_by`) REFERENCES `users`(`id`)
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- 3. SEED DATA AWAL (SESUAI SPREADSHEET)
-- ----------------------------------------------------------

INSERT INTO `master_uom` (`nama_uom`) VALUES
('Pcs'), ('Pack'), ('Donatsu'), ('Sak'), ('Liter'),
('Pack (200ml)'), ('Gr'), ('Jerigen'), ('Kg'), ('L'),
('Kaleng'), ('Galon'), ('Ml');

-- Master Bahan Utama (Resep) & Pendukung (Non-Resep)
INSERT INTO `master_bahan` (`sku`, `nama_bahan`, `kelompok_bahan`, `uom_beli_id`, `uom_stok_id`, `base_unit`, `conversion_unit`, `konversi_beli_ke_stok`, `faktor_yield_resep`) VALUES
('RM-AYAM', 'Ayam',               'BAHAN_RESEP', (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu'), (SELECT uom_id FROM master_uom WHERE nama_uom='Pcs'), 'Pcs', 'Donatsu', 48.0000,   1.0000),
('RM-KPL-AYAM', 'Kepala Ayam',        'BAHAN_RESEP', (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu'), (SELECT uom_id FROM master_uom WHERE nama_uom='Pcs'), 'Pcs', 'Donatsu', 1.0000,   1.0000),
('RM-ATI', 'Ati Ampela',         'BAHAN_RESEP', (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu'), (SELECT uom_id FROM master_uom WHERE nama_uom='Pack'), 'Pack', 'Donatsu', 1.0000, 100.0000),
('RM-SAMBEL-M', 'Sambel Merah Goang', 'BAHAN_RESEP', (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu'), (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu'), 'Donatsu', 'Donatsu', 1.0000, 30.0000),
('RM-SAMBEL-I', 'Sambel Ijo Terasi',  'BAHAN_RESEP', (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu'), (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu'), 'Donatsu', 'Donatsu', 1.0000, 30.0000),
('RM-JUKUT', 'Jukut',              'BAHAN_RESEP', (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu'), (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu'), 'Donatsu', 'Donatsu', 1.0000, 50.0000),
('RM-KUAH', 'Kuah Ungkep',        'BAHAN_RESEP', (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu'), (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu'), 'Donatsu', 'Donatsu', 1.0000, 100.0000),
('RM-TAHU', 'Tahu Goreng',        'BAHAN_RESEP', (SELECT uom_id FROM master_uom WHERE nama_uom='Pack'), (SELECT uom_id FROM master_uom WHERE nama_uom='Pack'), 'Pack', 'Pack', 1.0000, 6.0000),
('NR-BERAS', 'Beras',              'NON_RESEP',   (SELECT uom_id FROM master_uom WHERE nama_uom='Sak'), (SELECT uom_id FROM master_uom WHERE nama_uom='Sak'), 'Sak', 'Sak', 1.0000, 1.0000),
('NR-MINYAK', 'Minyak Goreng',      'NON_RESEP',   (SELECT uom_id FROM master_uom WHERE nama_uom='Liter'), (SELECT uom_id FROM master_uom WHERE nama_uom='Liter'), 'Liter', 'Liter', 1.0000, 1.0000),
('NR-SEASONING', 'Seasoning Jukut',    'NON_RESEP',   (SELECT uom_id FROM master_uom WHERE nama_uom='Pack'), (SELECT uom_id FROM master_uom WHERE nama_uom='Pack'), 'Pack', 'Pack', 1.0000, 1.0000),
('NR-GULA', 'Gula Pasir',         'NON_RESEP',   (SELECT uom_id FROM master_uom WHERE nama_uom='Kg'), (SELECT uom_id FROM master_uom WHERE nama_uom='Kg'), 'Kg', 'Kg', 1.0000, 1.0000),
('NR-ES', 'Es Batu',            'NON_RESEP',   (SELECT uom_id FROM master_uom WHERE nama_uom='Pack'), (SELECT uom_id FROM master_uom WHERE nama_uom='Pack'), 'Pack', 'Pack', 1.0000, 1.0000);

-- Salin daftar bahan ke tabel aplikasi agar halaman operasional siap dipakai.
INSERT INTO items (id, sku, name, category, base_unit, conversion_unit, conversion_factor, current_stock, min_stock, is_perishable, active)
SELECT bahan_id, sku, nama_bahan, kategori, base_unit, conversion_unit, konversi_beli_ke_stok, current_stock, min_stock, is_perishable, is_active
FROM master_bahan ORDER BY bahan_id;

-- Master Produk Jual (Termasuk Menu Paket)
INSERT INTO `master_produk_jual` (`product_code`, `product_name`, `tipe_menu`) VALUES
('AGB-1',  'Ati Ampela',                  'SATUAN'),
('AGB-2',  'Ayam Goreng Basah 1 Ekor',    'PAKET'),
('AGB-3',  'Ayam Goreng Basah 1 Potong',  'PAKET'),
('AGB-4',  'Ayam Goreng Basah 1/2 Ekor',  'PAKET'),
('AGB-9',  'Nasi Ayam Tumbuk Basah',      'PAKET'),
('AGB-13', 'Paket Lengkap',               'PAKET'),
('AGB-14', 'Sambal Hijau',                'SATUAN'),
('AGB-15', 'Sambal Merah',                'SATUAN'),
('AGB-16', 'Tahu Goreng',                 'SATUAN'),
('AGB-26', 'TEST FOOD SM',                'PAKET');

-- Master Resep / BOM (Pemetaan Menu & Paket ke Bahan Baku)
INSERT INTO `master_resep` (`product_code`, `bahan_id`, `qty_pakai`) VALUES
-- AGB-1: Ati Ampela
('AGB-1',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Ati Ampela'), 1.0000),
-- AGB-2: Ayam Goreng Basah 1 Ekor (Paket)
('AGB-2',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Ayam'), 4.0000),
('AGB-2',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Kepala Ayam'), 1.0000),
('AGB-2',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Merah Goang'), 2.0000),
('AGB-2',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Ijo Terasi'), 2.0000),
-- AGB-3: Ayam Goreng Basah 1 Potong (Paket)
('AGB-3',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Ayam'), 1.0000),
('AGB-3',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Merah Goang'), 1.0000),
('AGB-3',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Ijo Terasi'), 1.0000),
-- AGB-4: Ayam Goreng Basah 1/2 Ekor (Paket)
('AGB-4',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Ayam'), 2.0000),
('AGB-4',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Merah Goang'), 1.0000),
('AGB-4',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Ijo Terasi'), 1.0000),
-- AGB-9: Nasi Ayam Tumbuk Basah (Paket)
('AGB-9',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Ayam'), 1.0000),
('AGB-9',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Jukut'), 1.0000),
('AGB-9',  (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Merah Goang'), 1.0000),
-- AGB-13: Paket Lengkap (Paket)
('AGB-13', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Ayam'), 1.0000),
('AGB-13', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Jukut'), 1.0000),
('AGB-13', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Merah Goang'), 1.0000),
('AGB-13', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Ijo Terasi'), 1.0000),
-- AGB-14 & 15 & 16
('AGB-14', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Ijo Terasi'), 1.0000),
('AGB-15', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Merah Goang'), 1.0000),
('AGB-16', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Tahu Goreng'), 1.0000),
-- AGB-26: TEST FOOD SM (Paket)
('AGB-26', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Ayam'), 1.0000),
('AGB-26', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Kepala Ayam'), 1.0000),
('AGB-26', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Jukut'), 1.0000),
('AGB-26', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Merah Goang'), 1.0000),
('AGB-26', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Sambel Ijo Terasi'), 1.0000),
('AGB-26', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Ati Ampela'), 0.3000),
('AGB-26', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Tahu Goreng'), 1.0000);

-- ----------------------------------------------------------
-- 4. VIEW PERHITUNGAN PEMAKAIAN DARI PENJUALAN (BOM EXPLOSION)
-- ----------------------------------------------------------

CREATE OR REPLACE VIEW `v_pemakaian_resep_harian` AS
SELECT
  tp.tanggal,
  mr.bahan_id,
  mb.nama_bahan,
  SUM(tp.qty_terjual * mr.qty_pakai) AS total_takaran_kotor,
  mb.faktor_yield_resep,
  (SUM(tp.qty_terjual * mr.qty_pakai) / mb.faktor_yield_resep) AS qty_sold_stok
FROM transaksi_penjualan tp
JOIN master_resep mr ON tp.product_code = mr.product_code
JOIN master_bahan mb ON mr.bahan_id = mb.bahan_id
WHERE mb.kelompok_bahan = 'BAHAN_RESEP'
GROUP BY tp.tanggal, mr.bahan_id, mb.nama_bahan, mb.faktor_yield_resep;

-- ----------------------------------------------------------
-- 5. STORED PROCEDURE: HITUNG / REFRESH OPNAME HARIAN
-- ----------------------------------------------------------

DELIMITER //

CREATE PROCEDURE `sp_hitung_opname_harian`(
  IN p_tanggal DATE
)
BEGIN
  INSERT INTO stock_opname_harian (
    tanggal, bahan_id,
    beginning_stock, stock_in, sold_atau_out, mutasi_net,
    system_stock, actual_stock, variance_qty
  )
  SELECT
    p_tanggal AS tanggal,
    mb.bahan_id,
    -- 1. Beginning dari Actual Stock hari sebelumnya (t-1)
    COALESCE((
      SELECT soh_prev.actual_stock
      FROM stock_opname_harian soh_prev
      WHERE soh_prev.bahan_id = mb.bahan_id
        AND soh_prev.tanggal = DATE_SUB(p_tanggal, INTERVAL 1 DAY)
      LIMIT 1
    ), 0) AS beginning_stock,

    -- 2. Stock In (dikonversi ke satuan stok)
    COALESCE((
      SELECT SUM(tbm.qty_masuk * COALESCE(tbm.konversi_beli_snapshot, mb.konversi_beli_ke_stok))
      FROM transaksi_barang_masuk tbm
      WHERE tbm.bahan_id = mb.bahan_id
        AND tbm.tanggal = p_tanggal
    ), 0) AS stock_in,

    -- 3. Sold (dari resep POS) atau Out (pemakaian non-resep)
    CASE
      WHEN mb.kelompok_bahan = 'BAHAN_RESEP' THEN
        COALESCE((
          SELECT v.qty_sold_stok
          FROM v_pemakaian_resep_harian v
          WHERE v.bahan_id = mb.bahan_id
            AND v.tanggal = p_tanggal
        ), 0)
        + COALESCE((
          SELECT SUM(tmk.qty)
          FROM transaksi_mutasi_keluar tmk
          WHERE tmk.bahan_id = mb.bahan_id
            AND tmk.tanggal = p_tanggal
            AND tmk.jenis_transaksi IN ('MUTASI_KELUAR', 'PEMAKAIAN_NON_RESEP', 'WASTE')
        ), 0)
      ELSE
        COALESCE((
          SELECT SUM(tmk.qty)
          FROM transaksi_mutasi_keluar tmk
          WHERE tmk.bahan_id = mb.bahan_id
            AND tmk.tanggal = p_tanggal
            AND tmk.jenis_transaksi IN ('MUTASI_KELUAR', 'PEMAKAIAN_NON_RESEP', 'WASTE')
        ), 0)
    END AS sold_atau_out,

    -- 4. Mutasi Net (Mutasi Masuk - Mutasi Keluar)
    COALESCE((
      SELECT SUM(
        CASE
          WHEN tmk.jenis_transaksi = 'MUTASI_MASUK' THEN tmk.qty
          ELSE 0
        END
      )
      FROM transaksi_mutasi_keluar tmk
      WHERE tmk.bahan_id = mb.bahan_id
        AND tmk.tanggal = p_tanggal
    ), 0) AS mutasi_net,

    -- 5. System Stock (sementara 0, diupdate di bawah)
    0, 0, 0
  FROM master_bahan mb
  WHERE mb.is_active = 1
  ON DUPLICATE KEY UPDATE
    beginning_stock = VALUES(beginning_stock),
    stock_in        = VALUES(stock_in),
    sold_atau_out   = VALUES(sold_atau_out),
    mutasi_net      = VALUES(mutasi_net);

  -- Hitung System Stock & Variance berdasarkan Actual Stock yang sudah diinput
  UPDATE stock_opname_harian
  SET
    system_stock = beginning_stock + stock_in - sold_atau_out + mutasi_net,
    variance_qty = CASE WHEN is_counted = 1 THEN actual_stock - (beginning_stock + stock_in - sold_atau_out + mutasi_net) ELSE NULL END
  WHERE tanggal = p_tanggal;
END //

DELIMITER ;

-- ----------------------------------------------------------
-- 6. CONTOH SIMULASI DATA TANGGAL 2026-11-06 (SESUAI TAB '6')
-- ----------------------------------------------------------

-- Stok awal (dari actual_stock tanggal 2026-11-05)
INSERT INTO stock_opname_harian (tanggal, bahan_id, actual_stock, is_counted) VALUES
('2026-11-05', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Ayam'), 1836, 1),
('2026-11-05', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Kepala Ayam'), 438, 1),
('2026-11-05', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Ati Ampela'), 73, 1);

-- Penjualan tanggal 2026-11-06
INSERT INTO transaksi_penjualan (tanggal, channel, product_code, qty_terjual) VALUES
('2026-11-06', 'Dine In 1', 'AGB-1',  19),
('2026-11-06', 'Dine In 1', 'AGB-2',  47),
('2026-11-06', 'Dine In 1', 'AGB-3',  80),
('2026-11-06', 'Dine In 1', 'AGB-4',  36),
('2026-11-06', 'Dine In 1', 'AGB-9',  39),
('2026-11-06', 'Dine In 1', 'AGB-13', 343),
('2026-11-06', 'Dine In 1', 'AGB-14', 1),
('2026-11-06', 'Dine In 1', 'AGB-15', 4),
('2026-11-06', 'Dine In 1', 'AGB-16', 62),
('2026-11-06', 'Dine In 1', 'AGB-26', 2);

-- Barang Masuk tanggal 2026-11-06
INSERT INTO transaksi_barang_masuk (tanggal, bahan_id, qty_masuk, uom_id) VALUES
('2026-11-06', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Ayam'), 795, (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu')),
('2026-11-06', (SELECT bahan_id FROM master_bahan WHERE nama_bahan='Kepala Ayam'), 155, (SELECT uom_id FROM master_uom WHERE nama_uom='Donatsu'));

-- Jalankan perhitungan opname untuk tanggal 2026-11-06
CALL sp_hitung_opname_harian('2026-11-06');
