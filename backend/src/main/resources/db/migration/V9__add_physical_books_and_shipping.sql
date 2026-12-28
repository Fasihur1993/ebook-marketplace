CREATE TABLE physical_books (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    slug VARCHAR(220) NOT NULL UNIQUE,
    description TEXT NOT NULL,
    price NUMERIC(10, 2) NOT NULL CHECK (price > 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    category_id BIGINT NOT NULL REFERENCES categories(id),
    created_by BIGINT NOT NULL REFERENCES users(id),
    cover_image_path VARCHAR(500),
    sku VARCHAR(80) NOT NULL UNIQUE,
    isbn_print VARCHAR(20),
    binding_type VARCHAR(20) NOT NULL CHECK (binding_type IN ('PAPERBACK', 'HARDCOVER')),
    stock_quantity INTEGER NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    reserved_quantity INTEGER NOT NULL DEFAULT 0 CHECK (reserved_quantity >= 0 AND reserved_quantity <= stock_quantity),
    weight_grams INTEGER NOT NULL CHECK (weight_grams > 0),
    length_mm INTEGER NOT NULL CHECK (length_mm > 0),
    width_mm INTEGER NOT NULL CHECK (width_mm > 0),
    height_mm INTEGER NOT NULL CHECK (height_mm > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'UNPUBLISHED')),
    published_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_physical_books_status_created ON physical_books(status, created_at DESC);
CREATE INDEX idx_physical_books_category ON physical_books(category_id);

CREATE TABLE customer_addresses (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    full_name VARCHAR(150) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    address_line_1 VARCHAR(200) NOT NULL,
    address_line_2 VARCHAR(200),
    landmark VARCHAR(150),
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    postal_code VARCHAR(6) NOT NULL,
    country VARCHAR(80) NOT NULL DEFAULT 'India',
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_customer_addresses_user ON customer_addresses(user_id, is_default DESC, id DESC);

CREATE TABLE cart_items (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    product_type VARCHAR(20) NOT NULL CHECK (product_type IN ('DIGITAL', 'PHYSICAL')),
    product_id BIGINT NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity >= 1),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_cart_user_product UNIQUE(user_id, product_type, product_id),
    CONSTRAINT chk_cart_digital_quantity CHECK (product_type <> 'DIGITAL' OR quantity = 1)
);
CREATE INDEX idx_cart_items_user ON cart_items(user_id);

ALTER TABLE orders ADD COLUMN subtotal NUMERIC(10, 2) NOT NULL DEFAULT 0;
ALTER TABLE orders ADD COLUMN shipping_fee NUMERIC(10, 2) NOT NULL DEFAULT 0;
ALTER TABLE orders ADD COLUMN shipping_address_snapshot JSONB;
ALTER TABLE orders ADD COLUMN expires_at TIMESTAMPTZ;
UPDATE orders SET subtotal = total_amount;
ALTER TABLE orders ADD CONSTRAINT chk_orders_subtotal CHECK (subtotal >= 0);
ALTER TABLE orders ADD CONSTRAINT chk_orders_shipping_fee CHECK (shipping_fee >= 0);
ALTER TABLE orders DROP CONSTRAINT chk_orders_status;
ALTER TABLE orders ADD CONSTRAINT chk_orders_status CHECK (status IN (
    'PENDING_PAYMENT', 'PAYMENT_SUBMITTED', 'PAID', 'CANCELLED', 'EXPIRED',
    'PARTIALLY_FULFILLED', 'FULFILLED'
));

ALTER TABLE order_items ALTER COLUMN ebook_id DROP NOT NULL;
ALTER TABLE order_items ADD COLUMN physical_book_id BIGINT REFERENCES physical_books(id);
ALTER TABLE order_items ADD COLUMN product_type VARCHAR(20) NOT NULL DEFAULT 'DIGITAL';
ALTER TABLE order_items ADD COLUMN fulfillment_status VARCHAR(30);
ALTER TABLE order_items ADD COLUMN courier_name VARCHAR(120);
ALTER TABLE order_items ADD COLUMN tracking_number VARCHAR(120);
ALTER TABLE order_items ADD COLUMN tracking_url VARCHAR(500);
ALTER TABLE order_items ADD COLUMN shipped_at TIMESTAMPTZ;
ALTER TABLE order_items ADD COLUMN delivered_at TIMESTAMPTZ;
ALTER TABLE order_items DROP CONSTRAINT chk_order_items_quantity;
ALTER TABLE order_items ADD CONSTRAINT chk_order_items_type_reference CHECK (
    (product_type = 'DIGITAL' AND ebook_id IS NOT NULL AND physical_book_id IS NULL AND quantity = 1)
    OR (product_type = 'PHYSICAL' AND ebook_id IS NULL AND physical_book_id IS NOT NULL AND quantity >= 1)
);
CREATE UNIQUE INDEX uk_order_items_order_physical_book
    ON order_items(order_id, physical_book_id) WHERE physical_book_id IS NOT NULL;
CREATE INDEX idx_order_items_physical_book ON order_items(physical_book_id);

CREATE TABLE inventory_reservations (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_item_id BIGINT NOT NULL UNIQUE REFERENCES order_items(id) ON DELETE CASCADE,
    physical_book_id BIGINT NOT NULL REFERENCES physical_books(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'COMMITTED', 'RELEASED', 'EXPIRED')),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_inventory_reservations_expiry ON inventory_reservations(status, expires_at);

CREATE TABLE refunds (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_item_id BIGINT NOT NULL UNIQUE REFERENCES order_items(id),
    payment_id BIGINT NOT NULL REFERENCES payments(id),
    amount NUMERIC(10, 2) NOT NULL CHECK (amount > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'PROCESSED', 'FAILED')),
    provider_refund_id VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMPTZ
);
