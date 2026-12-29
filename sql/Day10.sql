USE mini_dairy;

CREATE TABLE IF NOT EXISTS wastage_log (
    wastage_id INT AUTO_INCREMENT PRIMARY KEY,
    batch_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity_wasted INT NOT NULL,
    estimated_loss DECIMAL(10, 2) NOT NULL,
    logged_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (product_id) REFERENCES products(product_id)
);
