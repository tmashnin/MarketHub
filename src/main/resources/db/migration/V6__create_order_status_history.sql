CREATE TABLE order_status_history (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id uuid NOT NULL,
    previous_status varchar(30),
    new_status varchar(30) NOT NULL,
    reason varchar(80) NOT NULL,
    changed_at timestamptz NOT NULL,
    CONSTRAINT fk_order_status_history_order FOREIGN KEY (order_id) REFERENCES customer_orders(id) ON DELETE CASCADE
);
CREATE INDEX ix_order_status_history_order_time ON order_status_history (order_id, changed_at, id);
INSERT INTO order_status_history (order_id, previous_status, new_status, reason, changed_at)
SELECT id, NULL, status, 'HISTORY_BASELINE', created_at FROM customer_orders;
