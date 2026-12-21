CREATE TABLE categories (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code varchar(40) NOT NULL UNIQUE,
    name varchar(80) NOT NULL
);

CREATE TABLE products (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code varchar(40) NOT NULL UNIQUE,
    name varchar(150) NOT NULL,
    category_id bigint NOT NULL,
    price numeric(12, 2) NOT NULL CHECK (price >= 0),
    quantity integer NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    CONSTRAINT fk_products_category
        FOREIGN KEY (category_id) REFERENCES categories(id)
);

CREATE UNIQUE INDEX uq_products_code_ci ON products (upper(code));
CREATE UNIQUE INDEX uq_categories_code_ci ON categories (upper(code));

INSERT INTO categories (code, name) VALUES
    ('kitchen', 'Кухня'),
    ('lighting', 'Освещение'),
    ('books', 'Книги');
