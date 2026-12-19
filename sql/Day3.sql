USE mini_dairy;

CREATE TABLE products (
    product_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    category ENUM('Milk', 'Curd', 'Ghee', 'Butter', 'Paneer') NOT NULL,
    unit VARCHAR(20) NOT NULL,
    price_per_unit DECIMAL(10, 2) NOT NULL,
    min_stock_threshold INT DEFAULT 10
);

CREATE TABLE stock_batches (
    batch_id INT AUTO_INCREMENT PRIMARY KEY,
    product_id INT NOT NULL,
    quantity INT NOT NULL,
    expiry_date DATE NOT NULL,
    added_date DATE DEFAULT (CURRENT_DATE),
    FOREIGN KEY (product_id) REFERENCES products(product_id)
);

INSERT INTO products (name, category, unit, price_per_unit, min_stock_threshold)
VALUES 
('Full Cream Milk', 'Milk', 'Litre', 66.00, 20),
('Fresh Curd', 'Curd', 'Pack', 35.00, 15);

INSERT INTO stock_batches (product_id, quantity, expiry_date)
VALUES
(1, 50, DATE_ADD(CURRENT_DATE, INTERVAL 2 DAY)),
(1, 10, DATE_SUB(CURRENT_DATE, INTERVAL 1 DAY)),
(2, 5,  DATE_ADD(CURRENT_DATE, INTERVAL 5 DAY));

SELECT * FROM products;
SELECT * FROM stock_batches;

