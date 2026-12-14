CREATE TABLE shop_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    recipient VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    address VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL,
    total DECIMAL(14,2) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    request_key VARCHAR(36) NOT NULL UNIQUE,
    CONSTRAINT fk_order_customer FOREIGN KEY (customer_id) REFERENCES app_users(id)
);
CREATE INDEX idx_order_customer ON shop_orders(customer_id);
CREATE TABLE order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(200) NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    CONSTRAINT fk_item_order FOREIGN KEY (order_id) REFERENCES shop_orders(id),
    CONSTRAINT fk_item_product FOREIGN KEY (product_id) REFERENCES products(id)
);
