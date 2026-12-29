-- =====================================================================
-- ShopSphere: Product Service Schema (productdb)
-- =====================================================================
USE productdb;

CREATE TABLE IF NOT EXISTS products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(2000) NULL,
    category VARCHAR(80) NOT NULL,
    brand VARCHAR(80) NULL,
    price DECIMAL(12, 2) NOT NULL CHECK (price > 0),
    quantity INT NOT NULL CHECK (quantity >= 0),
    image_url VARCHAR(500) NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_products_name (name),
    INDEX idx_products_category (category),
    INDEX idx_products_price (price),
    INDEX idx_products_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Sample development seed data (inserted only if table is empty)
INSERT INTO products (name, description, category, brand, price, quantity, image_url, active)
SELECT * FROM (
    SELECT 'AeroPro Wireless ANC Headphones' AS name,
           'Adaptive noise-cancelling over-ear headphones with 40-hour battery life and spatial audio.' AS description,
           'Electronics' AS category, 'SoundCraft' AS brand, 7999.00 AS price, 34 AS quantity,
           'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=800&q=80' AS image_url, 1 AS active
    UNION ALL SELECT 'LumenX 4K UltraSharp Monitor 27"', 'IPS 4K UHD creator monitor with USB-C 90W power delivery.', 'Electronics', 'LumenX', 28499.00, 14, 'https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=800&q=80', 1
    UNION ALL SELECT 'PulseFit Smart Watch Series 5', 'AMOLED always-on display, GPS tracking, SpO2 & heart-rate monitoring.', 'Electronics', 'PulseFit', 5499.00, 48, 'https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=800&q=80', 1
    UNION ALL SELECT 'KeyForge Mechanical Keyboard 75%', 'Hot-swappable gasket-mounted wireless mechanical keyboard.', 'Electronics', 'KeyForge', 6299.00, 22, 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=800&q=80', 1
    UNION ALL SELECT 'CloudStride Running Sneakers', 'Breathable engineered-mesh upper with dual-density foam midsole.', 'Fashion', 'CloudStride', 4299.00, 40, 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80', 1
    UNION ALL SELECT 'Verona Full-Grain Leather Backpack', 'Minimalist 18L commuter backpack fitting a 16-inch laptop.', 'Fashion', 'Verona', 6899.00, 9, 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=800&q=80', 1
    UNION ALL SELECT 'BaristaPro Espresso Maker', '15-bar stainless steel espresso machine with built-in steam wand.', 'Home & Living', 'BrewHaus', 16499.00, 7, 'https://images.unsplash.com/photo-1517668808822-9ebb02f2a0e6?auto=format&fit=crop&w=800&q=80', 1
    UNION ALL SELECT 'ZenFlow Cork Yoga Mat 6mm', 'Eco-friendly antimicrobial cork surface with natural rubber base.', 'Sports & Fitness', 'ZenFlow', 2199.00, 6, 'https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?auto=format&fit=crop&w=800&q=80', 1
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM products LIMIT 1);

-- Verification query
SELECT category, COUNT(*) AS product_count, SUM(quantity) AS total_units
FROM products
GROUP BY category
ORDER BY category;
