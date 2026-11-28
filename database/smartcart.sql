-- ============================================================================
-- SmartCart Database Setup Script
-- Project: SmartCart College Microproject
-- Target Database: MySQL 8.0+
-- File: database/smartcart.sql
-- ============================================================================

-- 1. Create and switch to the database
DROP DATABASE IF EXISTS smartcart_db;
CREATE DATABASE smartcart_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE smartcart_db;

-- ============================================================================
-- Table: users
-- Supports Customer and Admin roles, plus monthly budget for 'Budget Guardian'
-- ============================================================================
CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role ENUM('CUSTOMER', 'ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    monthly_budget DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ============================================================================
-- Table: categories
-- Product categories used for filtering and 'Smart Alternative Finder'
-- ============================================================================
CREATE TABLE categories (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255)
) ENGINE=InnoDB;

-- ============================================================================
-- Table: products
-- Catalog items with original price, discount percentage, and stock quantity
-- ============================================================================
CREATE TABLE products (
    id INT AUTO_INCREMENT PRIMARY KEY,
    category_id INT NOT NULL,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    price DECIMAL(10, 2) NOT NULL,                 -- Base price before product discount
    discount_percent DECIMAL(5, 2) NOT NULL DEFAULT 0.00, -- e.g. 15.00 for 15% discount
    stock_quantity INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_products_category
        FOREIGN KEY (category_id) REFERENCES categories(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ============================================================================
-- Table: cart_items
-- Persistent cart for users, supporting 'Duplicate Purchase Detector'
-- ============================================================================
CREATE TABLE cart_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    added_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_user_product_cart UNIQUE (user_id, product_id),
    CONSTRAINT fk_cart_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_cart_product
        FOREIGN KEY (product_id) REFERENCES products(id)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- Table: coupons
-- Discount vouchers used by the 'Price Transparency Checker'
-- ============================================================================
CREATE TABLE coupons (
    id INT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    discount_percentage DECIMAL(5, 2) NOT NULL,     -- e.g. 10.00 for 10%
    min_order_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    max_discount_amount DECIMAL(10, 2) NOT NULL DEFAULT 50.00,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ============================================================================
-- Table: orders
-- Stores the final bill breakdown for the 'Price Transparency Checker'
-- ============================================================================
CREATE TABLE orders (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    subtotal DECIMAL(10, 2) NOT NULL,              -- Sum of (unit_price * qty)
    product_discount DECIMAL(10, 2) NOT NULL DEFAULT 0.00, -- From item discounts
    coupon_code VARCHAR(20) DEFAULT NULL,
    coupon_discount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,  -- From applied coupon
    tax_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,       -- e.g. 5% tax
    delivery_charge DECIMAL(10, 2) NOT NULL DEFAULT 0.00,  -- Flat or tier-based
    final_payable DECIMAL(10, 2) NOT NULL,         -- Final charged amount
    order_status ENUM('PLACED', 'SHIPPED', 'DELIVERED', 'CANCELLED') NOT NULL DEFAULT 'PLACED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_orders_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ============================================================================
-- Table: order_items
-- Line-item snapshot of every product purchased in an order
-- ============================================================================
CREATE TABLE order_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(10, 2) NOT NULL,            -- Price at purchase time
    line_total DECIMAL(10, 2) NOT NULL,            -- quantity * unit_price
    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id) REFERENCES orders(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_order_items_product
        FOREIGN KEY (product_id) REFERENCES products(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ============================================================================
-- Table: wishlist
-- Saves saved-for-later items per customer
-- ============================================================================
CREATE TABLE wishlist (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    product_id INT NOT NULL,
    added_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_user_product_wishlist UNIQUE (user_id, product_id),
    CONSTRAINT fk_wishlist_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_wishlist_product
        FOREIGN KEY (product_id) REFERENCES products(id)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;


-- ============================================================================
-- SEED DATA
-- ============================================================================

-- 1. Initial Categories
INSERT INTO categories (id, name, description) VALUES
(1, 'Audio & Headphones', 'Wireless earbuds, studio headphones, and wired earphones'),
(2, 'Computers & Accessories', 'Laptops, mechanical keyboards, mice, and monitors'),
(3, 'Smart Wearables', 'Fitness trackers, smartwatches, and accessories'),
(4, 'Desk & Everyday Essentials', 'Water bottles, desk pads, backpacks, and organizers');

-- 2. Initial Users
-- Note: 'password' is kept clean and plain/simple for microproject demonstration
INSERT INTO users (id, full_name, email, password, role, monthly_budget) VALUES
(1, 'System Administrator', 'admin@smartcart.com', 'admin123', 'ADMIN', 0.00),
(2, 'John Student', 'student@smartcart.com', 'student123', 'CUSTOMER', 150.00),
(3, 'Alice Walker', 'alice@smartcart.com', 'alice123', 'CUSTOMER', 500.00);

-- 3. Realistic Sample Products
-- Products in the same category have distinct price points to demonstrate
-- the 'Smart Alternative Finder' (suggesting cheaper, in-stock alternatives).
-- Also includes varying stock levels (high stock, low stock, and out-of-stock).
INSERT INTO products (category_id, name, description, price, discount_percent, stock_quantity) VALUES
-- Category 1: Audio & Headphones
(1, 'Sony WH-1000XM5 Noise-Canceling Headphones', 'Premium wireless ANC headphones with industry-leading sound.', 399.99, 10.00, 8),
(1, 'Anker Soundcore Life Q30 Wireless ANC', 'Affordable active noise-canceling over-ear headphones with 40h battery.', 79.99, 15.00, 25),
(1, 'JBL Tune 510BT Wireless On-Ear Headphones', 'Pure bass wireless on-ear headphones with lightweight folding design.', 49.95, 0.00, 30),
(1, 'Sony MDR-ZX110 Wired Stereo Headphones', 'Essential budget-friendly tangle-free wired headphones.', 14.99, 0.00, 50),

-- Category 2: Computers & Accessories
(2, 'Apple Magic Keyboard with Touch ID', 'Slim wireless keyboard with built-in biometric authentication.', 149.00, 5.00, 12),
(2, 'Keychron K2 Mechanical Keyboard', 'Wireless Bluetooth 75% compact mechanical keyboard with RGB.', 79.99, 10.00, 20),
(2, 'Redragon K552 RGB Mechanical Keyboard', 'Durable compact wired gaming keyboard with blue tactile switches.', 39.99, 0.00, 35),
(2, 'Logitech MX Master 3S Wireless Mouse', 'Ergonomic precision mouse for productivity and coding.', 99.99, 0.00, 15),
(2, 'Logitech M330 Silent Wireless Mouse', 'Silent clicks with contoured 24-month battery wireless design.', 22.99, 10.00, 40),
(2, 'Dell UltraSharp 27-inch 4K USB-C Monitor', 'High-end IPS display with 99% sRGB color accuracy.', 529.99, 12.00, 0), -- Out of stock test item
(2, 'Acer 23.8-inch Full HD Zero-Frame Monitor', 'Budget 1080p IPS monitor with 100Hz refresh rate.', 99.99, 5.00, 14),

-- Category 3: Smart Wearables
(3, 'Apple Watch Series 9 GPS 45mm', 'Advanced fitness tracker with ECG, Blood Oxygen, and Always-On display.', 429.00, 5.00, 6),
(3, 'Amazfit GTS 4 Mini Smartwatch', 'Ultra-slim smartwatch with AMOLED display, GPS, and 15-day battery.', 89.99, 10.00, 18),
(3, 'Xiaomi Smart Band 8 Active', 'Lightweight 1.47-inch fitness tracker with 50+ workout modes.', 24.99, 0.00, 45),

-- Category 4: Desk & Everyday Essentials
(4, 'Hydro Flask 32 oz Wide Mouth Bottle', 'Double-wall vacuum insulated stainless steel tumbler.', 44.95, 0.00, 20),
(4, 'Simple Modern 32 oz Insulated Bottle', 'Durable stainless steel vacuum flask with straw lid.', 21.99, 10.00, 35),
(4, 'Nalgene Tritan 32 oz BPA-Free Bottle', 'Ultra-lightweight and shatterproof everyday water bottle.', 12.99, 0.00, 50);

-- 4. Initial Coupons (For Price Transparency Checker)
INSERT INTO coupons (code, discount_percentage, min_order_amount, max_discount_amount) VALUES
('WELCOME10', 10.00, 30.00, 20.00),
('STUDENT20', 20.00, 50.00, 40.00),
('MEGA50', 50.00, 150.00, 75.00);

-- 5. Sample Wishlist Items (For John Student)
INSERT INTO wishlist (user_id, product_id) VALUES
(2, 1), -- John wishlisted Sony WH-1000XM5
(2, 8); -- John wishlisted Logitech MX Master 3S

-- 6. Sample Cart Items (For John Student to test immediate cart loading)
INSERT INTO cart_items (user_id, product_id, quantity) VALUES
(2, 2, 1), -- Anker Soundcore Life Q30
(2, 9, 1); -- Logitech M330 Silent Mouse
