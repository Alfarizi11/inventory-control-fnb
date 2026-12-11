CREATE TABLE master_uom (
    uom_id INT AUTO_INCREMENT PRIMARY KEY,
    nama_uom VARCHAR(50) NOT NULL UNIQUE
);
CREATE TABLE master_bahan (
    bahan_id INT AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(40) NOT NULL UNIQUE,
    nama_bahan VARCHAR(100) NOT NULL UNIQUE,
    kategori VARCHAR(30) NOT NULL DEFAULT 'RAW_MATERIAL',
    kelompok_bahan VARCHAR(20) NOT NULL DEFAULT 'BAHAN_RESEP' CHECK (kelompok_bahan IN ('BAHAN_RESEP', 'NON_RESEP')),
    uom_beli_id INT NOT NULL,
    uom_stok_id INT NOT NULL,
    base_unit VARCHAR(20) NOT NULL,
    conversion_unit VARCHAR(20) NOT NULL,
    konversi_beli_ke_stok DECIMAL(12,4) NOT NULL DEFAULT 1 CHECK (konversi_beli_ke_stok > 0),
    faktor_yield_resep DECIMAL(12,4) NOT NULL DEFAULT 1 CHECK (faktor_yield_resep > 0),
    current_stock DECIMAL(14,3) NOT NULL DEFAULT 0,
    min_stock DECIMAL(14,3) NOT NULL DEFAULT 0,
    harga_beli DECIMAL(14,2) NOT NULL DEFAULT 0,
    harga_jual DECIMAL(14,2) NOT NULL DEFAULT 0,
    is_perishable BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_field_item_buy_uom FOREIGN KEY (uom_beli_id) REFERENCES master_uom(uom_id),
    CONSTRAINT fk_field_item_stock_uom FOREIGN KEY (uom_stok_id) REFERENCES master_uom(uom_id)
);
CREATE TABLE master_produk_jual (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_code VARCHAR(20) NOT NULL UNIQUE,
    product_name VARCHAR(150) NOT NULL,
    tipe_menu VARCHAR(10) NOT NULL DEFAULT 'SATUAN' CHECK (tipe_menu IN ('SATUAN', 'PAKET')),
    harga_jual DECIMAL(14,2) NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);
CREATE TABLE master_resep (
    resep_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipe_id BIGINT,
    product_code VARCHAR(20) NOT NULL,
    bahan_id INT NOT NULL,
    qty_pakai DECIMAL(14,4) NOT NULL CHECK (qty_pakai > 0),
    CONSTRAINT uq_recipe_product_ingredient UNIQUE (product_code, bahan_id),
    CONSTRAINT fk_recipe_product_id FOREIGN KEY (recipe_id) REFERENCES master_produk_jual(id) ON DELETE CASCADE,
    CONSTRAINT fk_recipe_product_code FOREIGN KEY (product_code) REFERENCES master_produk_jual(product_code) ON DELETE CASCADE,
    CONSTRAINT fk_recipe_field_ingredient FOREIGN KEY (bahan_id) REFERENCES master_bahan(bahan_id)
);
CREATE TABLE transaksi_penjualan (
    penjualan_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tanggal DATE NOT NULL,
    channel VARCHAR(30) NOT NULL CHECK (channel IN ('Dine In 1', 'TA 1', 'Dine In 2', 'TA 2')),
    product_code VARCHAR(20) NOT NULL,
    qty_terjual INT NOT NULL CHECK (qty_terjual > 0),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_field_sale_product FOREIGN KEY (product_code) REFERENCES master_produk_jual(product_code)
);
CREATE INDEX idx_field_sale_date ON transaksi_penjualan(tanggal, product_code);
CREATE TABLE transaksi_barang_masuk (
    barang_in_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tanggal DATE NOT NULL,
    bahan_id INT NOT NULL,
    qty_masuk DECIMAL(12,4) NOT NULL CHECK (qty_masuk > 0),
    uom_id INT NOT NULL,
    supplier_id BIGINT,
    purchase_order_line_id BIGINT,
    konversi_beli_snapshot DECIMAL(12,4),
    batch_number VARCHAR(80),
    harga_beli DECIMAL(14,2) NOT NULL DEFAULT 0,
    keterangan VARCHAR(255),
    created_by BIGINT,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_field_receipt_item FOREIGN KEY (bahan_id) REFERENCES master_bahan(bahan_id),
    CONSTRAINT fk_field_receipt_uom FOREIGN KEY (uom_id) REFERENCES master_uom(uom_id),
    CONSTRAINT fk_field_receipt_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id),
    CONSTRAINT fk_field_receipt_po_line FOREIGN KEY (purchase_order_line_id) REFERENCES purchase_order_lines(id),
    CONSTRAINT fk_field_receipt_user FOREIGN KEY (created_by) REFERENCES users(id)
);
CREATE INDEX idx_field_receipt_date ON transaksi_barang_masuk(tanggal, bahan_id);
CREATE TABLE transaksi_mutasi_keluar (
    mutasi_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tanggal DATE NOT NULL,
    bahan_id INT NOT NULL,
    jenis_transaksi VARCHAR(30) NOT NULL CHECK (jenis_transaksi IN ('MUTASI_MASUK', 'MUTASI_KELUAR', 'PEMAKAIAN_NON_RESEP', 'WASTE')),
    qty DECIMAL(12,4) NOT NULL CHECK (qty > 0),
    uom_id INT NOT NULL,
    catatan VARCHAR(255),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_field_mutation_item FOREIGN KEY (bahan_id) REFERENCES master_bahan(bahan_id),
    CONSTRAINT fk_field_mutation_uom FOREIGN KEY (uom_id) REFERENCES master_uom(uom_id)
);
CREATE INDEX idx_field_mutation_date ON transaksi_mutasi_keluar(tanggal, bahan_id, jenis_transaksi);
