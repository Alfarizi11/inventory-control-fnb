CREATE TABLE IF NOT EXISTS master_uom (
    uom_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nama_uom VARCHAR(50) NOT NULL UNIQUE
);
CREATE TABLE IF NOT EXISTS master_bahan (
    bahan_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(40) NOT NULL UNIQUE,
    nama_bahan VARCHAR(100) NOT NULL UNIQUE,
    kategori VARCHAR(30) NOT NULL DEFAULT 'RAW_MATERIAL',
    kelompok_bahan ENUM('BAHAN_RESEP', 'NON_RESEP') NOT NULL DEFAULT 'BAHAN_RESEP',
    uom_beli_id INT NOT NULL,
    uom_stok_id INT NOT NULL,
    base_unit VARCHAR(20) NOT NULL,
    conversion_unit VARCHAR(20) NOT NULL,
    konversi_beli_ke_stok DECIMAL(12,4) NOT NULL DEFAULT 1,
    faktor_yield_resep DECIMAL(12,4) NOT NULL DEFAULT 1,
    current_stock DECIMAL(14,3) NOT NULL DEFAULT 0,
    min_stock DECIMAL(14,3) NOT NULL DEFAULT 0,
    harga_beli DECIMAL(14,2) NOT NULL DEFAULT 0,
    harga_jual DECIMAL(14,2) NOT NULL DEFAULT 0,
    is_perishable TINYINT(1) NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_field_item_buy_uom FOREIGN KEY (uom_beli_id) REFERENCES master_uom(uom_id),
    CONSTRAINT fk_field_item_stock_uom FOREIGN KEY (uom_stok_id) REFERENCES master_uom(uom_id),
    CONSTRAINT chk_field_item_conversion CHECK (konversi_beli_ke_stok > 0),
    CONSTRAINT chk_field_item_yield CHECK (faktor_yield_resep > 0)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS master_produk_jual (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    product_code VARCHAR(20) NOT NULL UNIQUE,
    product_name VARCHAR(150) NOT NULL,
    tipe_menu ENUM('SATUAN', 'PAKET') NOT NULL DEFAULT 'SATUAN',
    harga_jual DECIMAL(14,2) NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS master_resep (
    resep_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    recipe_id BIGINT,
    product_code VARCHAR(20) NOT NULL,
    bahan_id INT NOT NULL,
    qty_pakai DECIMAL(14,4) NOT NULL,
    UNIQUE KEY uq_recipe_product_ingredient (product_code, bahan_id),
    CONSTRAINT fk_recipe_product_id FOREIGN KEY (recipe_id) REFERENCES master_produk_jual(id) ON DELETE CASCADE,
    CONSTRAINT fk_recipe_product_code FOREIGN KEY (product_code) REFERENCES master_produk_jual(product_code) ON DELETE CASCADE,
    CONSTRAINT fk_recipe_field_ingredient FOREIGN KEY (bahan_id) REFERENCES master_bahan(bahan_id),
    CONSTRAINT chk_field_recipe_quantity CHECK (qty_pakai > 0)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS transaksi_penjualan (
    penjualan_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    tanggal DATE NOT NULL,
    channel ENUM('Dine In 1', 'TA 1', 'Dine In 2', 'TA 2') NOT NULL DEFAULT 'Dine In 1',
    product_code VARCHAR(20) NOT NULL,
    qty_terjual INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_field_sale_date (tanggal, product_code),
    CONSTRAINT fk_field_sale_product FOREIGN KEY (product_code) REFERENCES master_produk_jual(product_code),
    CONSTRAINT chk_field_sale_quantity CHECK (qty_terjual > 0)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS transaksi_barang_masuk (
    barang_in_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    tanggal DATE NOT NULL,
    bahan_id INT NOT NULL,
    qty_masuk DECIMAL(12,4) NOT NULL,
    uom_id INT NOT NULL,
    supplier_id BIGINT,
    purchase_order_line_id BIGINT,
    konversi_beli_snapshot DECIMAL(12,4),
    batch_number VARCHAR(80),
    harga_beli DECIMAL(14,2) NOT NULL DEFAULT 0,
    keterangan VARCHAR(255),
    created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_field_receipt_date (tanggal, bahan_id),
    CONSTRAINT fk_field_receipt_item FOREIGN KEY (bahan_id) REFERENCES master_bahan(bahan_id),
    CONSTRAINT fk_field_receipt_uom FOREIGN KEY (uom_id) REFERENCES master_uom(uom_id),
    CONSTRAINT fk_field_receipt_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id),
    CONSTRAINT fk_field_receipt_po_line FOREIGN KEY (purchase_order_line_id) REFERENCES purchase_order_lines(id),
    CONSTRAINT fk_field_receipt_user FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT chk_field_receipt_quantity CHECK (qty_masuk > 0),
    CONSTRAINT chk_field_receipt_conversion CHECK (konversi_beli_snapshot IS NULL OR konversi_beli_snapshot > 0)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS transaksi_mutasi_keluar (
    mutasi_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    tanggal DATE NOT NULL,
    bahan_id INT NOT NULL,
    jenis_transaksi ENUM('MUTASI_MASUK', 'MUTASI_KELUAR', 'PEMAKAIAN_NON_RESEP', 'WASTE') NOT NULL,
    qty DECIMAL(12,4) NOT NULL,
    uom_id INT NOT NULL,
    catatan VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_field_mutation_date (tanggal, bahan_id, jenis_transaksi),
    CONSTRAINT fk_field_mutation_item FOREIGN KEY (bahan_id) REFERENCES master_bahan(bahan_id),
    CONSTRAINT fk_field_mutation_uom FOREIGN KEY (uom_id) REFERENCES master_uom(uom_id),
    CONSTRAINT chk_field_mutation_quantity CHECK (qty > 0)
) ENGINE=InnoDB;

INSERT IGNORE INTO master_uom (nama_uom)
SELECT units.unit_name
FROM (
    SELECT base_unit AS unit_name FROM items
    UNION
    SELECT conversion_unit AS unit_name FROM items
) units;

INSERT INTO master_bahan (
    sku, nama_bahan, kategori, kelompok_bahan, uom_beli_id, uom_stok_id,
    base_unit, conversion_unit, konversi_beli_ke_stok, faktor_yield_resep,
    current_stock, min_stock, is_perishable, is_active
)
SELECT i.sku, i.name, i.category,
       CASE WHEN i.category = 'RAW_MATERIAL' THEN 'BAHAN_RESEP' ELSE 'NON_RESEP' END,
       buy_uom.uom_id, stock_uom.uom_id, i.base_unit, i.conversion_unit,
       i.conversion_factor, 1, i.current_stock, i.min_stock, i.is_perishable, i.active
FROM items i
JOIN master_uom buy_uom ON buy_uom.nama_uom = i.conversion_unit
JOIN master_uom stock_uom ON stock_uom.nama_uom = i.base_unit
LEFT JOIN master_bahan existing_item ON existing_item.sku = i.sku
WHERE existing_item.bahan_id IS NULL
ORDER BY i.id;

INSERT INTO master_produk_jual (product_code, product_name, tipe_menu, harga_jual, is_active)
SELECT CONCAT('APP-', CAST(p.id AS CHAR)), p.name, 'PAKET', 0, p.active
FROM menu_packages p
LEFT JOIN master_produk_jual existing_product
    ON existing_product.product_name = p.name
    OR existing_product.product_code = CONCAT('APP-', CAST(p.id AS CHAR))
WHERE existing_product.id IS NULL
ORDER BY p.id;

INSERT INTO master_resep (recipe_id, product_code, bahan_id, qty_pakai)
SELECT p.id, CONCAT('APP-', CAST(p.id AS CHAR)), b.bahan_id, pc.quantity
FROM package_components pc
JOIN menu_packages p ON p.id = pc.recipe_id
JOIN items i ON i.id = pc.item_id
JOIN master_bahan b ON b.sku = i.sku
JOIN master_produk_jual product ON product.product_code = CONCAT('APP-', CAST(p.id AS CHAR))
LEFT JOIN master_resep existing_recipe
    ON existing_recipe.product_code = product.product_code AND existing_recipe.bahan_id = b.bahan_id
WHERE existing_recipe.resep_id IS NULL;
