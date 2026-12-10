INSERT INTO roles (id, role_name, description) VALUES
 (1, 'ROLE_SUPER_ADMIN', 'Administrator sistem'),
 (2, 'ROLE_HEAD_WAREHOUSE', 'Kepala gudang'),
 (3, 'ROLE_PURCHASING', 'Staff purchasing'),
 (4, 'ROLE_CASHIER', 'Kasir dan POS'),
 (5, 'ROLE_OPERATIONAL_MANAGER', 'Manajer operasional');

INSERT INTO users (id, username, password_hash, enabled) VALUES
 (1, 'superadmin', '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', TRUE),
 (2, 'warehouse',  '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', TRUE),
 (3, 'purchasing', '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', TRUE),
 (4, 'cashier',    '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', TRUE),
 (5, 'manager',    '$2a$10$DlVBH1lzfSWNqiAyeRJmXeC29qfxE2cdsz3j4wXjJB6pP61PhZjTu', TRUE);
INSERT INTO user_roles (user_id, role_id) VALUES (1,1),(2,2),(3,3),(4,4),(5,5);

INSERT INTO suppliers (id, name, contact_name, phone, email, lead_time_days, active) VALUES
 (1, 'Segar Jaya Foods', 'Budi Santoso', '081200000101', 'sales@segarjaya.example', 1, TRUE),
 (2, 'Beras Nusantara', 'Siti Rahma', '081200000102', 'order@berasnusantara.example', 2, TRUE),
 (3, 'Kemasan Prima', 'Andi Wijaya', '081200000103', 'halo@kemasanprima.example', 4, TRUE);

INSERT INTO items (id, sku, name, category, base_unit, conversion_unit, conversion_factor, current_stock, min_stock, is_perishable, active) VALUES
 (1, 'RM-AYAM-001', 'Dada Ayam', 'RAW_MATERIAL', 'kg', 'box', 10.000, 1.250, 2.000, TRUE, TRUE),
 (2, 'RM-BERAS-001', 'Beras Premium', 'RAW_MATERIAL', 'kg', 'karung', 25.000, 20.000, 5.000, FALSE, TRUE),
 (3, 'RM-MINYAK-001', 'Minyak Goreng', 'RAW_MATERIAL', 'L', 'jerigen', 5.000, 4.000, 5.000, FALSE, TRUE),
 (4, 'RM-CABAI-001', 'Cabai Rawit', 'RAW_MATERIAL', 'kg', 'kg', 1.000, 0.500, 1.000, TRUE, TRUE),
 (5, 'RM-TAHU-001', 'Tahu Putih', 'RAW_MATERIAL', 'pcs', 'karton', 40.000, 1.000, 3.000, TRUE, TRUE),
 (6, 'RM-TELUR-001', 'Telur Ayam', 'RAW_MATERIAL', 'pcs', 'box', 12.000, 14.000, 20.000, TRUE, TRUE),
 (7, 'RM-TOMAT-001', 'Tomat', 'RAW_MATERIAL', 'kg', 'kg', 1.000, 0.750, 2.000, TRUE, TRUE),
 (8, 'RM-TEPUNG-001', 'Tepung Bumbu', 'RAW_MATERIAL', 'kg', 'karung', 10.000, 6.000, 4.000, FALSE, TRUE),
 (9, 'PK-BOWL-001', 'Rice Bowl 750 ml', 'PACKAGING', 'pcs', 'karton', 50.000, 100.000, 30.000, FALSE, TRUE),
 (10, 'RM-SIRUP-001', 'Sirup Gula Aren', 'RAW_MATERIAL', 'L', 'botol', 1.000, 2.500, 1.500, FALSE, TRUE);

INSERT INTO item_batches (id, item_id, supplier_id, batch_number, initial_qty, remaining_qty, purchase_price, expired_date, version) VALUES
 (1, 1, 1, 'DEMO-AYAM-01', 1.250, 1.250, 92000.00, CURRENT_DATE + 3, 0),
 (2, 2, 2, 'DEMO-BERAS-01', 20.000, 20.000, 14500.00, NULL, 0),
 (3, 3, 1, 'DEMO-MINYAK-01', 4.000, 4.000, 18000.00, NULL, 0),
 (4, 4, 1, 'DEMO-CABAI-01', 0.500, 0.500, 48000.00, CURRENT_DATE + 2, 0),
 (5, 5, 1, 'DEMO-TAHU-01', 1.000, 1.000, 1200.00, CURRENT_DATE + 3, 0),
 (6, 6, 1, 'DEMO-TELUR-01', 14.000, 14.000, 2200.00, CURRENT_DATE + 7, 0),
 (7, 7, 1, 'DEMO-TOMAT-01', 0.750, 0.750, 16000.00, CURRENT_DATE + 1, 0),
 (8, 8, 1, 'DEMO-TEPUNG-01', 6.000, 6.000, 13000.00, NULL, 0),
 (9, 9, 3, 'DEMO-BOWL-01', 100.000, 100.000, 850.00, NULL, 0),
 (10, 10, 1, 'DEMO-SIRUP-01', 2.500, 2.500, 39000.00, NULL, 0);

INSERT INTO stock_movements (item_id, batch_id, type, quantity, reference_note) VALUES
 (1,1,'IN',1.250,'Seed demo'),(2,2,'IN',20.000,'Seed demo'),(3,3,'IN',4.000,'Seed demo'),
 (4,4,'IN',0.500,'Seed demo'),(5,5,'IN',1.000,'Seed demo'),(6,6,'IN',14.000,'Seed demo'),
 (7,7,'IN',0.750,'Seed demo'),(8,8,'IN',6.000,'Seed demo'),(9,9,'IN',100.000,'Seed demo'),(10,10,'IN',2.500,'Seed demo');

INSERT INTO menu_packages (id, name, active) VALUES
 (1, 'Paket Ayam Geprek Komplit', TRUE),
 (2, 'Paket Telur Sambal', TRUE),
 (3, 'Paket Tahu Crispy', TRUE);
INSERT INTO package_components (recipe_id, item_id, quantity) VALUES
 (1,1,0.150),(1,2,0.200),(1,4,0.025),(1,9,1.000),
 (2,6,2.000),(2,2,0.200),(2,4,0.020),(2,9,1.000),
 (3,5,3.000),(3,8,0.050),(3,9,1.000);

INSERT INTO alert_notifications (alert_key, kind, item_id, message, active) VALUES
 ('LOW_STOCK:1','LOW_STOCK',1,'Stok Dada Ayam mencapai batas minimum (1.250 kg).',TRUE),
 ('LOW_STOCK:3','LOW_STOCK',3,'Stok Minyak Goreng mencapai batas minimum (4.000 L).',TRUE),
 ('LOW_STOCK:4','LOW_STOCK',4,'Stok Cabai Rawit mencapai batas minimum (0.500 kg).',TRUE),
 ('LOW_STOCK:5','LOW_STOCK',5,'Stok Tahu Putih mencapai batas minimum (1.000 pcs).',TRUE),
 ('LOW_STOCK:6','LOW_STOCK',6,'Stok Telur Ayam mencapai batas minimum (14.000 pcs).',TRUE),
 ('LOW_STOCK:7','LOW_STOCK',7,'Stok Tomat mencapai batas minimum (0.750 kg).',TRUE);
INSERT INTO alert_notifications (alert_key, kind, item_id, batch_id, message, active) VALUES
 ('BATCH_EXPIRY:1','EXPIRING',1,1,'Batch DEMO-AYAM-01 Dada Ayam kedaluwarsa dalam 3 hari.',TRUE),
 ('BATCH_EXPIRY:4','EXPIRING',4,4,'Batch DEMO-CABAI-01 Cabai Rawit kedaluwarsa dalam 2 hari.',TRUE),
 ('BATCH_EXPIRY:5','EXPIRING',5,5,'Batch DEMO-TAHU-01 Tahu Putih kedaluwarsa dalam 3 hari.',TRUE),
 ('BATCH_EXPIRY:6','EXPIRING',6,6,'Batch DEMO-TELUR-01 Telur Ayam kedaluwarsa dalam 7 hari.',TRUE),
 ('BATCH_EXPIRY:7','EXPIRING',7,7,'Batch DEMO-TOMAT-01 Tomat kedaluwarsa dalam 1 hari.',TRUE);

SELECT setval(pg_get_serial_sequence('roles','id'), (SELECT MAX(id) FROM roles));
SELECT setval(pg_get_serial_sequence('users','id'), (SELECT MAX(id) FROM users));
SELECT setval(pg_get_serial_sequence('suppliers','id'), (SELECT MAX(id) FROM suppliers));
SELECT setval(pg_get_serial_sequence('items','id'), (SELECT MAX(id) FROM items));
SELECT setval(pg_get_serial_sequence('item_batches','id'), (SELECT MAX(id) FROM item_batches));
SELECT setval(pg_get_serial_sequence('menu_packages','id'), (SELECT MAX(id) FROM menu_packages));
