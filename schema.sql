CREATE DATABASE IF NOT EXISTS smart_inventory_db;
USE smart_inventory_db;

DROP TABLE IF EXISTS sales_history;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS suppliers;

-- 1. Suppliers Table
CREATE TABLE suppliers (
    supplier_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    contact_email VARCHAR(100) NOT NULL,
    lead_time_days INT NOT NULL DEFAULT 3
);

-- 2. Products Table
CREATE TABLE products (
    product_id INT AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(30) UNIQUE NOT NULL,
    name VARCHAR(120) NOT NULL,
    category VARCHAR(60) NOT NULL,
    unit_price DECIMAL(10, 2) NOT NULL,
    cost_price DECIMAL(10, 2) NOT NULL,
    current_stock INT NOT NULL DEFAULT 0,
    supplier_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id)
);

-- 3. Historical Sales Table (Feeds the Forecasting Engine)
CREATE TABLE sales_history (
    sale_id INT AUTO_INCREMENT PRIMARY KEY,
    product_id INT NOT NULL,
    quantity_sold INT NOT NULL,
    sale_date DATE NOT NULL,
    revenue DECIMAL(10, 2) NOT NULL,
    FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE CASCADE,
    INDEX idx_product_date (product_id, sale_date)
);

-- Seed Suppliers
INSERT INTO suppliers (name, contact_email, lead_time_days) VALUES
('Apex Tech Distributors', 'orders@apextech.io', 4),
('Global Office Essentials', 'supply@globaloffice.com', 2),
('Nova Peripheral Systems', 'logistics@novaperipherals.in', 5);

-- Seed Products
INSERT INTO products (sku, name, category, unit_price, cost_price, current_stock, supplier_id) VALUES
('SKU-101', 'Wireless Mechanical Keyboard', 'Electronics', 89.99, 48.00, 18, 1),
('SKU-102', '27-inch 4K IPS Monitor', 'Electronics', 329.00, 210.00, 9, 1),
('SKU-103', 'Ergonomic Mesh Office Chair', 'Furniture', 249.50, 145.00, 42, 2),
('SKU-104', 'USB-C 10-in-1 Docking Station', 'Accessories', 64.00, 31.00, 14, 3),
('SKU-105', 'Noise-Cancelling Studio Headset', 'Electronics', 159.00, 88.00, 65, 1),
('SKU-106', 'A4 Premium Copy Paper (5-Ream Box)', 'Office Supplies', 28.50, 16.00, 11, 2);

-- Seed 14 Days of Historical Sales Trends (Relative to CURDATE())
INSERT INTO sales_history (product_id, quantity_sold, sale_date, revenue) VALUES
(1, 2, DATE_SUB(CURDATE(), INTERVAL 13 DAY), 179.98),
(1, 3, DATE_SUB(CURDATE(), INTERVAL 12 DAY), 269.97),
(1, 2, DATE_SUB(CURDATE(), INTERVAL 11 DAY), 179.98),
(1, 4, DATE_SUB(CURDATE(), INTERVAL 10 DAY), 359.96),
(1, 3, DATE_SUB(CURDATE(), INTERVAL 9 DAY),  269.97),
(1, 5, DATE_SUB(CURDATE(), INTERVAL 8 DAY),  449.95),
(1, 4, DATE_SUB(CURDATE(), INTERVAL 7 DAY),  359.96),
(1, 5, DATE_SUB(CURDATE(), INTERVAL 6 DAY),  449.95),
(1, 6, DATE_SUB(CURDATE(), INTERVAL 5 DAY),  539.94),
(1, 5, DATE_SUB(CURDATE(), INTERVAL 4 DAY),  449.95),
(1, 7, DATE_SUB(CURDATE(), INTERVAL 3 DAY),  629.93),
(1, 6, DATE_SUB(CURDATE(), INTERVAL 2 DAY),  539.94),
(1, 8, DATE_SUB(CURDATE(), INTERVAL 1 DAY),  719.92),
(1, 7, CURDATE(),                            629.93),

(2, 1, DATE_SUB(CURDATE(), INTERVAL 12 DAY), 329.00),
(2, 2, DATE_SUB(CURDATE(), INTERVAL 10 DAY), 658.00),
(2, 1, DATE_SUB(CURDATE(), INTERVAL 8 DAY),  329.00),
(2, 2, DATE_SUB(CURDATE(), INTERVAL 6 DAY),  658.00),
(2, 3, DATE_SUB(CURDATE(), INTERVAL 4 DAY),  987.00),
(2, 2, DATE_SUB(CURDATE(), INTERVAL 2 DAY),  658.00),
(2, 3, DATE_SUB(CURDATE(), INTERVAL 1 DAY),  987.00),
(2, 2, CURDATE(),                            658.00),

(3, 1, DATE_SUB(CURDATE(), INTERVAL 11 DAY), 249.50),
(3, 2, DATE_SUB(CURDATE(), INTERVAL 7 DAY),  499.00),
(3, 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY),  249.50),
(3, 2, DATE_SUB(CURDATE(), INTERVAL 1 DAY),  499.00),

(4, 2, DATE_SUB(CURDATE(), INTERVAL 10 DAY), 128.00),
(4, 3, DATE_SUB(CURDATE(), INTERVAL 8 DAY),  192.00),
(4, 3, DATE_SUB(CURDATE(), INTERVAL 6 DAY),  192.00),
(4, 4, DATE_SUB(CURDATE(), INTERVAL 4 DAY),  256.00),
(4, 5, DATE_SUB(CURDATE(), INTERVAL 2 DAY),  320.00),
(4, 4, DATE_SUB(CURDATE(), INTERVAL 1 DAY),  256.00),
(4, 5, CURDATE(),                            320.00),

(5, 1, DATE_SUB(CURDATE(), INTERVAL 13 DAY), 159.00),
(5, 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY),  159.00),

(6, 3, DATE_SUB(CURDATE(), INTERVAL 9 DAY),  85.50),
(6, 4, DATE_SUB(CURDATE(), INTERVAL 7 DAY),  114.00),
(6, 4, DATE_SUB(CURDATE(), INTERVAL 5 DAY),  114.00),
(6, 5, DATE_SUB(CURDATE(), INTERVAL 3 DAY),  142.50),
(6, 6, DATE_SUB(CURDATE(), INTERVAL 1 DAY),  171.00),
(6, 5, CURDATE(),                            142.50);
