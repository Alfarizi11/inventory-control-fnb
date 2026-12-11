CREATE TABLE permissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    permission_code VARCHAR(60) NOT NULL UNIQUE,
    description VARCHAR(160) NOT NULL
);
CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permission_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE,
    CONSTRAINT fk_role_permission_permission FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);
CREATE TABLE user_permissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    decision VARCHAR(10) NOT NULL CHECK (decision IN ('ALLOW', 'DENY')),
    CONSTRAINT uq_user_permission UNIQUE (user_id, permission_id),
    CONSTRAINT fk_user_permission_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_permission_permission FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);
CREATE TABLE purchase_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_number VARCHAR(40) NOT NULL UNIQUE,
    supplier_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ORDERED', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED')),
    notes VARCHAR(255),
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_purchase_order_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id),
    CONSTRAINT fk_purchase_order_user FOREIGN KEY (created_by) REFERENCES users(id)
);
CREATE TABLE purchase_order_lines (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    purchase_order_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    quantity DECIMAL(14,3) NOT NULL CHECK (quantity > 0),
    unit_price DECIMAL(14,2) NOT NULL DEFAULT 0,
    received_quantity DECIMAL(14,3) NOT NULL DEFAULT 0 CHECK (received_quantity >= 0),
    CONSTRAINT fk_purchase_order_line_order FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders(id),
    CONSTRAINT fk_purchase_order_line_item FOREIGN KEY (item_id) REFERENCES items(id)
);
CREATE INDEX idx_purchase_order_status_created ON purchase_orders(status, created_at);
CREATE TABLE stock_opname_harian (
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
    CONSTRAINT uq_stock_opname_harian UNIQUE (tanggal, bahan_id),
    CONSTRAINT fk_stock_opname_item FOREIGN KEY (bahan_id) REFERENCES items(id),
    CONSTRAINT fk_stock_opname_user FOREIGN KEY (counted_by) REFERENCES users(id)
);

INSERT INTO permissions (permission_code, description) VALUES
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

UPDATE roles SET role_name = 'ROLE_SYSTEM_OWNER', description = 'Admin / System Owner' WHERE role_name = 'ROLE_SUPER_ADMIN';
UPDATE roles SET role_name = 'ROLE_MANAGER', description = 'Manager / Operasional' WHERE role_name = 'ROLE_OPERATIONAL_MANAGER';
UPDATE users SET username = 'owner' WHERE username = 'superadmin' AND NOT EXISTS (SELECT 1 FROM users WHERE username = 'owner');
UPDATE users SET enabled = FALSE WHERE username IN ('warehouse', 'cashier');
DELETE FROM user_roles WHERE role_id IN (SELECT id FROM roles WHERE role_name IN ('ROLE_HEAD_WAREHOUSE', 'ROLE_CASHIER'));
DELETE FROM roles WHERE role_name IN ('ROLE_HEAD_WAREHOUSE', 'ROLE_CASHIER');

INSERT INTO roles (role_name, description) SELECT 'ROLE_SYSTEM_OWNER', 'Admin / System Owner' WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ROLE_SYSTEM_OWNER');
INSERT INTO roles (role_name, description) SELECT 'ROLE_PURCHASING', 'Purchasing / Purchaser' WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ROLE_PURCHASING');
INSERT INTO roles (role_name, description) SELECT 'ROLE_MANAGER', 'Manager / Operasional' WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ROLE_MANAGER');
INSERT INTO users (username, password_hash, enabled) SELECT 'owner', '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', TRUE WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'owner');
INSERT INTO users (username, password_hash, enabled) SELECT 'purchasing', '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', TRUE WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'purchasing');
INSERT INTO users (username, password_hash, enabled) SELECT 'manager', '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', TRUE WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'manager');
INSERT INTO user_roles (user_id, role_id) SELECT u.id, r.id FROM users u JOIN roles r ON r.role_name = 'ROLE_SYSTEM_OWNER' WHERE u.username = 'owner' AND NOT EXISTS (SELECT 1 FROM user_roles ur WHERE ur.user_id = u.id AND ur.role_id = r.id);
INSERT INTO user_roles (user_id, role_id) SELECT u.id, r.id FROM users u JOIN roles r ON r.role_name = 'ROLE_PURCHASING' WHERE u.username = 'purchasing' AND NOT EXISTS (SELECT 1 FROM user_roles ur WHERE ur.user_id = u.id AND ur.role_id = r.id);
INSERT INTO user_roles (user_id, role_id) SELECT u.id, r.id FROM users u JOIN roles r ON r.role_name = 'ROLE_MANAGER' WHERE u.username = 'manager' AND NOT EXISTS (SELECT 1 FROM user_roles ur WHERE ur.user_id = u.id AND ur.role_id = r.id);
INSERT INTO role_permissions (role_id, permission_id) SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.role_name = 'ROLE_SYSTEM_OWNER';
INSERT INTO role_permissions (role_id, permission_id) SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_code IN ('DASHBOARD_READ','PRODUCT_READ','STOCK_READ','STOCK_IN','PURCHASE_ORDER_MANAGE','STOCK_HISTORY_READ','SUPPLIER_READ') WHERE r.role_name = 'ROLE_PURCHASING';
INSERT INTO role_permissions (role_id, permission_id) SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_code IN ('DASHBOARD_READ','PRODUCT_READ','STOCK_READ','STOCK_OUT','STOCK_HISTORY_READ','STOCK_OPNAME_MANAGE','STOCK_OPNAME_REPORT','DAILY_REPORT_READ','REPORT_READ','ALERT_MANAGE') WHERE r.role_name = 'ROLE_MANAGER';
