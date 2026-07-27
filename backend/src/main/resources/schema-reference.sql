-- =====================================================================
-- E-COMMERCE DATABASE SCHEMA (PostgreSQL)
-- Exactly matches the provided ER Diagram
-- Run this manually if you don't want Hibernate auto-ddl to create tables
-- =====================================================================

CREATE DATABASE ems_db;
-- \c ecommerce_db

-- ---------------------------------------------------------------------
-- addresses
-- ---------------------------------------------------------------------
CREATE TABLE addresses (
    address_id     BIGSERIAL PRIMARY KEY,
    building_name  VARCHAR(255),
    city           VARCHAR(255),
    country        VARCHAR(255),
    pincode        VARCHAR(255),
    state          VARCHAR(255),
    street         VARCHAR(255)
);

-- ---------------------------------------------------------------------
-- users
-- ---------------------------------------------------------------------
CREATE TABLE users (
    user_id        BIGSERIAL PRIMARY KEY,
    email          VARCHAR(255) UNIQUE NOT NULL,
    first_name     VARCHAR(20),
    last_name      VARCHAR(20),
    mobile_number  VARCHAR(10),
    password       VARCHAR(255) NOT NULL
);

-- ---------------------------------------------------------------------
-- roles
-- ---------------------------------------------------------------------
CREATE TABLE roles (
    role_id    BIGSERIAL PRIMARY KEY,
    role_name  VARCHAR(255)
);

-- ---------------------------------------------------------------------
-- user_role (composite PK, many-to-many between users & roles)
-- ---------------------------------------------------------------------
CREATE TABLE user_role (
    user_id  BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    role_id  BIGINT NOT NULL REFERENCES roles(role_id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

-- ---------------------------------------------------------------------
-- user_address (composite PK, many-to-many between users & addresses)
-- ---------------------------------------------------------------------
CREATE TABLE user_address (
    user_id     BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    address_id  BIGINT NOT NULL REFERENCES addresses(address_id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, address_id)
);

-- ---------------------------------------------------------------------
-- categories
-- ---------------------------------------------------------------------
CREATE TABLE categories (
    category_id    BIGSERIAL PRIMARY KEY,
    category_name  VARCHAR(255) NOT NULL
);

-- ---------------------------------------------------------------------
-- products
-- ---------------------------------------------------------------------
CREATE TABLE products (
    product_id     BIGSERIAL PRIMARY KEY,
    description    VARCHAR(255),
    discount       DOUBLE PRECISION DEFAULT 0,
    image          VARCHAR(255),
    price          DOUBLE PRECISION NOT NULL,
    product_name   VARCHAR(255) NOT NULL,
    quantity       INT DEFAULT 0,
    special_price  DOUBLE PRECISION,
    category_id    BIGINT REFERENCES categories(category_id) ON DELETE SET NULL
);

-- ---------------------------------------------------------------------
-- carts
-- ---------------------------------------------------------------------
CREATE TABLE carts (
    cart_id      BIGSERIAL PRIMARY KEY,
    total_price  DOUBLE PRECISION DEFAULT 0,
    user_id      BIGINT REFERENCES users(user_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- cart_items
-- ---------------------------------------------------------------------
CREATE TABLE cart_items (
    cart_item_id   BIGSERIAL PRIMARY KEY,
    discount       DOUBLE PRECISION DEFAULT 0,
    product_price  DOUBLE PRECISION NOT NULL,
    quantity       INT NOT NULL,
    cart_id        BIGINT REFERENCES carts(cart_id) ON DELETE CASCADE,
    product_id     BIGINT REFERENCES products(product_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- payments
-- ---------------------------------------------------------------------
CREATE TABLE payments (
    payment_id        BIGSERIAL PRIMARY KEY,
    payment_method    VARCHAR(255) NOT NULL,
    payment_reference VARCHAR(255),
    payment_status    VARCHAR(50) DEFAULT 'PENDING'
);

-- ---------------------------------------------------------------------
-- orders
-- ---------------------------------------------------------------------
CREATE TABLE orders (
    order_id      BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255),
    order_date    DATE NOT NULL,
    order_status  VARCHAR(255),
    total_amount  DOUBLE PRECISION NOT NULL,
    payment_id    BIGINT REFERENCES payments(payment_id)
);

-- ---------------------------------------------------------------------
-- order_items
-- ---------------------------------------------------------------------
CREATE TABLE order_items (
    order_item_id       BIGSERIAL PRIMARY KEY,
    discount            DOUBLE PRECISION DEFAULT 0,
    ordered_product_price DOUBLE PRECISION NOT NULL,
    quantity            INT NOT NULL,
    order_id            BIGINT REFERENCES orders(order_id) ON DELETE CASCADE,
    product_id          BIGINT REFERENCES products(product_id)
);

-- =====================================================================
-- Sample seed data
-- =====================================================================
INSERT INTO roles (role_name) VALUES ('ROLE_USER'), ('ROLE_ADMIN'), ('ROLE_SELLER');

INSERT INTO categories (category_name) VALUES
('Electronics'), ('Fashion'), ('Home & Kitchen'), ('Books'), ('Beauty');
