ALTER TABLE payments
    ADD COLUMN provider_order_id VARCHAR(200);

CREATE UNIQUE INDEX uk_payments_provider_order_id
    ON payments(provider_order_id)
    WHERE provider_order_id IS NOT NULL;
