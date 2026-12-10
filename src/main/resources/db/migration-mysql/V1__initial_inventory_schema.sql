CREATE TABLE items (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL,
    category VARCHAR(30) NOT NULL,
    base_unit VARCHAR(20) NOT NULL,
    conversion_unit VARCHAR(20) NOT NULL,
    conversion_factor DECIMAL(14,3) NOT NULL CHECK (conversion_factor > 0),
    current_stock DECIMAL(14,3) NOT NULL DEFAULT 0 CHECK (current_stock >= 0),
    min_stock DECIMAL(14,3) NOT NULL DEFAULT 0 CHECK (min_stock >= 0),
    is_perishable BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE INDEX idx_items_sku ON items(sku);

CREATE TABLE stock_movements (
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
CREATE INDEX idx_stock_movements_ingredient_created ON stock_movements(item_id, created_at);

CREATE TABLE item_batches (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    item_id BIGINT NOT NULL,
    supplier_id BIGINT,
    batch_number VARCHAR(80) NOT NULL,
    initial_qty DECIMAL(14,3) NOT NULL CHECK (initial_qty > 0),
    remaining_qty DECIMAL(14,3) NOT NULL CHECK (remaining_qty >= 0),
    purchase_price DECIMAL(14,2) NOT NULL DEFAULT 0 CHECK (purchase_price >= 0),
    expired_date DATE,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_item_batch_ingredient_number UNIQUE (item_id, batch_number),
    CONSTRAINT fk_item_batch_ingredient FOREIGN KEY (item_id) REFERENCES items(id)
);
CREATE INDEX idx_item_batches_fefo ON item_batches(item_id, expired_date, id);
CREATE INDEX idx_item_batches_expired_date ON item_batches(expired_date);
ALTER TABLE stock_movements ADD CONSTRAINT fk_stock_movement_batch FOREIGN KEY (batch_id) REFERENCES item_batches(id);
CREATE INDEX idx_stock_movements_batch_created ON stock_movements(batch_id, created_at);

CREATE TABLE menu_packages (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE package_components (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    recipe_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    quantity DECIMAL(14,3) NOT NULL CHECK (quantity > 0),
    CONSTRAINT uq_package_component UNIQUE(recipe_id, item_id),
    CONSTRAINT fk_recipe_ingredient_recipe FOREIGN KEY (recipe_id) REFERENCES menu_packages(id) ON DELETE CASCADE,
    CONSTRAINT fk_recipe_ingredient_ingredient FOREIGN KEY (item_id) REFERENCES items(id)
);

CREATE TABLE alert_notifications (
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
CREATE INDEX idx_alert_active ON alert_notifications(active, kind);

CREATE TABLE suppliers (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE,
    contact_name VARCHAR(100),
    phone VARCHAR(40),
    email VARCHAR(160),
    lead_time_days INTEGER NOT NULL CHECK (lead_time_days >= 0),
    active BOOLEAN NOT NULL DEFAULT TRUE
);
ALTER TABLE item_batches ADD CONSTRAINT fk_item_batch_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id);

CREATE TABLE roles (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    role_name VARCHAR(40) NOT NULL UNIQUE,
    description VARCHAR(160)
);

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(80) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES roles(id)
);
