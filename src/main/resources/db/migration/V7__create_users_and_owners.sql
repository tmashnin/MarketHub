CREATE TABLE app_users (
    id uuid PRIMARY KEY,
    email varchar(254) NOT NULL,
    display_name varchar(100) NOT NULL,
    password_hash varchar(100) NOT NULL,
    role varchar(20) NOT NULL CHECK (role IN ('CUSTOMER', 'ADMIN')),
    created_at timestamptz NOT NULL
);
CREATE UNIQUE INDEX uq_app_users_email_ci ON app_users (lower(email));

ALTER TABLE carts ADD COLUMN user_id uuid;
ALTER TABLE carts ADD CONSTRAINT fk_carts_user FOREIGN KEY (user_id) REFERENCES app_users(id);
ALTER TABLE customer_orders ADD COLUMN user_id uuid;
ALTER TABLE customer_orders ADD CONSTRAINT fk_customer_orders_user FOREIGN KEY (user_id) REFERENCES app_users(id);
CREATE INDEX ix_carts_user_id ON carts(user_id);
CREATE INDEX ix_customer_orders_user_id ON customer_orders(user_id);
