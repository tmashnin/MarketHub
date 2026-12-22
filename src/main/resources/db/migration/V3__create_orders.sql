CREATE TABLE customer_orders (
    id uuid PRIMARY KEY,
    recipient_name varchar(150) NOT NULL,
    delivery_address varchar(500) NOT NULL,
    status varchar(30) NOT NULL,
    created_at timestamptz NOT NULL
);

CREATE TABLE order_items (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id uuid NOT NULL,
    product_code varchar(40) NOT NULL,
    product_name varchar(150) NOT NULL,
    unit_price numeric(12, 2) NOT NULL CHECK (unit_price >= 0),
    quantity integer NOT NULL CHECK (quantity > 0),
    line_total numeric(12, 2) NOT NULL CHECK (line_total >= 0),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES customer_orders(id) ON DELETE CASCADE
);
CREATE INDEX ix_order_items_order_id ON order_items(order_id);
