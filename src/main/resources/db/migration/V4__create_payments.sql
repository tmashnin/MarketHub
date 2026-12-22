CREATE TABLE payments (
    id uuid PRIMARY KEY,
    order_id uuid NOT NULL,
    idempotency_key varchar(100) NOT NULL,
    amount numeric(12, 2) NOT NULL CHECK (amount >= 0),
    status varchar(20) NOT NULL,
    provider_reference varchar(100) NOT NULL,
    created_at timestamptz NOT NULL,
    CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES customer_orders(id),
    CONSTRAINT uq_payments_order_idempotency UNIQUE (order_id, idempotency_key)
);
