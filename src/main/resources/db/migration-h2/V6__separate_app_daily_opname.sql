CREATE TABLE app_stock_opname_harian (
    opname_id BIGINT AUTO_INCREMENT PRIMARY KEY,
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
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_app_stock_opname_harian UNIQUE (tanggal, bahan_id),
    CONSTRAINT fk_app_stock_opname_item FOREIGN KEY (bahan_id) REFERENCES items(id),
    CONSTRAINT fk_app_stock_opname_user FOREIGN KEY (counted_by) REFERENCES users(id)
);

INSERT INTO app_stock_opname_harian (
    opname_id, tanggal, bahan_id, beginning_stock, stock_in, sold_atau_out,
    mutasi_net, system_stock, actual_stock, variance_qty, catatan_selisih,
    is_counted, counted_by, updated_at
)
SELECT old_opname.opname_id, old_opname.tanggal, old_opname.bahan_id,
       old_opname.beginning_stock, old_opname.stock_in, old_opname.sold_atau_out,
       old_opname.mutasi_net, old_opname.system_stock, old_opname.actual_stock,
       old_opname.variance_qty, old_opname.catatan_selisih, old_opname.is_counted,
       old_opname.counted_by, old_opname.updated_at
FROM stock_opname_harian old_opname
JOIN items existing_item ON existing_item.id = old_opname.bahan_id
WHERE NOT EXISTS (
    SELECT 1 FROM app_stock_opname_harian current_opname
    WHERE current_opname.tanggal = old_opname.tanggal
      AND current_opname.bahan_id = old_opname.bahan_id
);
