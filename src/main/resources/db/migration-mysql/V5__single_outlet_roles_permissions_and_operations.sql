-- Tables used by the existing Spring Boot inventory UI; created here as well
-- so an imported db_inventory_opname.sql can run the application immediately.
CREATE TABLE IF NOT EXISTS items (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL UNIQUE,
    category VARCHAR(30) NOT NULL,
    base_unit VARCHAR(20) NOT NULL,
    conversion_unit VARCHAR(20) NOT NULL,
    conversion_factor DECIMAL(14,3) NOT NULL,
    current_stock DECIMAL(14,3) NOT NULL DEFAULT 0,
    min_stock DECIMAL(14,3) NOT NULL DEFAULT 0,
    is_perishable BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE IF NOT EXISTS stock_movements (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    item_id BIGINT NOT NULL,
    batch_id BIGINT,
    type VARCHAR(30) NOT NULL,
    quantity DECIMAL(14,3) NOT NULL,
    reference_note VARCHAR(200),
    reason VARCHAR(40),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_stock_movement_ingredient FOREIGN KEY (item_id) REFERENCES items(id)
);
CREATE TABLE IF NOT EXISTS item_batches (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    item_id BIGINT NOT NULL,
    supplier_id BIGINT,
    batch_number VARCHAR(80) NOT NULL,
    initial_qty DECIMAL(14,3) NOT NULL,
    remaining_qty DECIMAL(14,3) NOT NULL,
    purchase_price DECIMAL(14,2) NOT NULL DEFAULT 0,
    expired_date DATE,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_item_batch_ingredient_number UNIQUE (item_id, batch_number),
    CONSTRAINT fk_item_batch_ingredient FOREIGN KEY (item_id) REFERENCES items(id),
    CONSTRAINT fk_item_batch_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id)
);
CREATE TABLE IF NOT EXISTS menu_packages (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE IF NOT EXISTS package_components (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    recipe_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    quantity DECIMAL(14,3) NOT NULL,
    CONSTRAINT uq_package_component UNIQUE (recipe_id, item_id),
    CONSTRAINT fk_recipe_ingredient_recipe FOREIGN KEY (recipe_id) REFERENCES menu_packages(id) ON DELETE CASCADE,
    CONSTRAINT fk_recipe_ingredient_ingredient FOREIGN KEY (item_id) REFERENCES items(id)
);
CREATE TABLE IF NOT EXISTS alert_notifications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    alert_key VARCHAR(180) NOT NULL UNIQUE,
    kind VARCHAR(20) NOT NULL,
    item_id BIGINT,
    batch_id BIGINT,
    message VARCHAR(300) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    resolved_at TIMESTAMP(6),
    CONSTRAINT fk_alert_ingredient FOREIGN KEY (item_id) REFERENCES items(id),
    CONSTRAINT fk_alert_batch FOREIGN KEY (batch_id) REFERENCES item_batches(id)
);

CREATE TABLE IF NOT EXISTS permissions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    permission_code VARCHAR(60) NOT NULL UNIQUE,
    description VARCHAR(160) NOT NULL
);

CREATE TABLE IF NOT EXISTS role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permission_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE,
    CONSTRAINT fk_role_permission_permission FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS user_permissions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    decision VARCHAR(10) NOT NULL,
    CONSTRAINT uq_user_permission UNIQUE (user_id, permission_id),
    CONSTRAINT chk_user_permission_decision CHECK (decision IN ('ALLOW', 'DENY')),
    CONSTRAINT fk_user_permission_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_permission_permission FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS purchase_orders (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_number VARCHAR(40) NOT NULL UNIQUE,
    supplier_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    notes VARCHAR(255),
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_purchase_order_status CHECK (status IN ('DRAFT', 'ORDERED', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED')),
    CONSTRAINT fk_purchase_order_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id),
    CONSTRAINT fk_purchase_order_user FOREIGN KEY (created_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS purchase_order_lines (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    purchase_order_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    quantity DECIMAL(14,3) NOT NULL,
    unit_price DECIMAL(14,2) NOT NULL DEFAULT 0,
    received_quantity DECIMAL(14,3) NOT NULL DEFAULT 0,
    CONSTRAINT chk_purchase_order_line_qty CHECK (quantity > 0 AND received_quantity >= 0),
    CONSTRAINT fk_purchase_order_line_order FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders(id),
    CONSTRAINT fk_purchase_order_line_item FOREIGN KEY (item_id) REFERENCES items(id)
);
CREATE INDEX idx_purchase_order_status_created ON purchase_orders(status, created_at);

CREATE TABLE IF NOT EXISTS stock_opname_harian (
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
    UNIQUE KEY uq_stock_opname_harian (tanggal, bahan_id),
    CONSTRAINT fk_stock_opname_item FOREIGN KEY (bahan_id) REFERENCES items(id),
    CONSTRAINT fk_stock_opname_user FOREIGN KEY (counted_by) REFERENCES users(id)
);

INSERT IGNORE INTO permissions (permission_code, description) VALUES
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

UPDATE roles SET role_name = 'ROLE_SYSTEM_OWNER', description = 'Admin / System Owner'
 WHERE role_name = 'ROLE_SUPER_ADMIN';
UPDATE roles SET role_name = 'ROLE_MANAGER', description = 'Manager / Operasional'
 WHERE role_name = 'ROLE_OPERATIONAL_MANAGER';
UPDATE users SET username = 'owner'
 WHERE username = 'superadmin' AND NOT EXISTS (SELECT 1 FROM (SELECT id FROM users WHERE username = 'owner') existing_owner);
UPDATE users SET enabled = FALSE WHERE username IN ('warehouse', 'cashier');
DELETE ur FROM user_roles ur JOIN roles r ON r.id = ur.role_id
 WHERE r.role_name IN ('ROLE_HEAD_WAREHOUSE', 'ROLE_CASHIER');
DELETE FROM roles WHERE role_name IN ('ROLE_HEAD_WAREHOUSE', 'ROLE_CASHIER');

INSERT INTO roles (role_name, description)
SELECT 'ROLE_SYSTEM_OWNER', 'Admin / System Owner' WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ROLE_SYSTEM_OWNER');
INSERT INTO roles (role_name, description)
SELECT 'ROLE_PURCHASING', 'Purchasing / Purchaser' WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ROLE_PURCHASING');
INSERT INTO roles (role_name, description)
SELECT 'ROLE_MANAGER', 'Manager / Operasional' WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ROLE_MANAGER');

INSERT INTO users (username, password_hash, enabled)
SELECT 'owner', '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', TRUE
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'owner');
INSERT INTO users (username, password_hash, enabled)
SELECT 'purchasing', '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', TRUE
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'purchasing');
INSERT INTO users (username, password_hash, enabled)
SELECT 'manager', '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', TRUE
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'manager');

INSERT IGNORE INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.role_name = 'ROLE_SYSTEM_OWNER' WHERE u.username = 'owner';
INSERT IGNORE INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.role_name = 'ROLE_PURCHASING' WHERE u.username = 'purchasing';
INSERT IGNORE INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.role_name = 'ROLE_MANAGER' WHERE u.username = 'manager';

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.role_name = 'ROLE_SYSTEM_OWNER';
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_code IN
 ('DASHBOARD_READ','PRODUCT_READ','STOCK_READ','STOCK_IN','PURCHASE_ORDER_MANAGE','STOCK_HISTORY_READ','SUPPLIER_READ')
WHERE r.role_name = 'ROLE_PURCHASING';
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_code IN
 ('DASHBOARD_READ','PRODUCT_READ','STOCK_READ','STOCK_OUT','STOCK_HISTORY_READ','STOCK_OPNAME_MANAGE','STOCK_OPNAME_REPORT','DAILY_REPORT_READ','REPORT_READ','ALERT_MANAGE')
WHERE r.role_name = 'ROLE_MANAGER';
