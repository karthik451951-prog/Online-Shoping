-- =====================================================================
-- ShopSphere: User Service Schema (userdb)
-- Note: Default ADMIN user is seeded securely at application startup
-- via AdminBootstrapRunner using BCrypt (never store plain-text SQL passwords).
-- =====================================================================
USE userdb;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password VARCHAR(255) NOT NULL,
    phone VARCHAR(25) NULL,
    address VARCHAR(500) NULL,
    role ENUM('CUSTOMER', 'ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_users_email (email),
    INDEX idx_users_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Verification query (never selects password hash)
SELECT id, full_name, email, role, created_at FROM users ORDER BY id;
