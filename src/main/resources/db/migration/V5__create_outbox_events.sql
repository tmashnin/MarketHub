CREATE TABLE outbox_events (
    id uuid PRIMARY KEY,
    event_type varchar(40) NOT NULL,
    order_id uuid NOT NULL,
    payment_id uuid NOT NULL,
    status varchar(20) NOT NULL,
    attempts integer NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    created_at timestamptz NOT NULL,
    available_at timestamptz NOT NULL,
    claimed_until timestamptz,
    delivered_at timestamptz,
    last_error varchar(500),
    CONSTRAINT fk_outbox_order FOREIGN KEY (order_id) REFERENCES customer_orders(id),
    CONSTRAINT fk_outbox_payment FOREIGN KEY (payment_id) REFERENCES payments(id),
    CONSTRAINT uq_outbox_event_order UNIQUE (event_type, order_id)
);
CREATE INDEX ix_outbox_ready ON outbox_events (status, available_at, created_at);
