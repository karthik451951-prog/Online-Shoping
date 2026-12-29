-- =====================================================================
-- ShopSphere Database Initialization Script (MySQL 8.x)
-- Creates four strictly independent databases (Database-per-Service).
-- NO cross-database foreign keys are allowed.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS productdb
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS userdb
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS orderdb
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS paymentdb
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- Optional: Grant privileges to a dedicated app user (uncomment & replace password for production)
-- CREATE USER IF NOT EXISTS 'shopsphere'@'%' IDENTIFIED BY 'change_me_db_password';
-- GRANT ALL PRIVILEGES ON productdb.* TO 'shopsphere'@'%';
-- GRANT ALL PRIVILEGES ON userdb.* TO 'shopsphere'@'%';
-- GRANT ALL PRIVILEGES ON orderdb.* TO 'shopsphere'@'%';
-- GRANT ALL PRIVILEGES ON paymentdb.* TO 'shopsphere'@'%';
-- FLUSH PRIVILEGES;
