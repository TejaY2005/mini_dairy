USE mini_dairy;

CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash CHAR(64) NOT NULL,
    role ENUM('ADMIN', 'STAFF') NOT NULL DEFAULT 'STAFF',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- Default accounts (passwords are SHA-256 hashed)
INSERT IGNORE INTO users (full_name, username, password_hash, role) VALUES
('Store Admin', 'admin', SHA2('admin123', 256), 'ADMIN'),
('Dairy Staff', 'staff', SHA2('staff123', 256), 'STAFF');
