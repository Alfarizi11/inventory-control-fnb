CREATE TABLE IF NOT EXISTS app_stock_opname_harian (
    opname_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    tanggal DATE NOT NULL,
    bahan_id BIGINT NOT NULL,
    beginning_stock DECIMAL(14,4) NOT NULL DEFAULT 0,
    stock_in DECIMAL(14,4) NOT NULL DEFAULT 0,
    sold_atau_out DECIMAL(14,4) NOT NULL DEFAULT 0,
    mutasi_net DECIMAL(14,4) NOT NULL DEFAULT 0,
    system_stock DECIMAL(14,4) NOT NULL DEFAULT 0,
    actual_stock DECIMAL(14,4),
    variance_qty DECIMAL(14,4),
    catatan_selisih VARCHAR(255),
    is_counted BOOLEAN NOT NULL DEFAULT FALSE,
    counted_by BIGINT,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    UNIQUE KEY uq_app_stock_opname_harian (tanggal, bahan_id),
    CONSTRAINT fk_app_stock_opname_item FOREIGN KEY (bahan_id) REFERENCES items(id),
    CONSTRAINT fk_app_stock_opname_user FOREIGN KEY (counted_by) REFERENCES users(id)
) ENGINE=InnoDB;
