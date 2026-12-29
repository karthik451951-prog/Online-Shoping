-- =====================================================================
-- ShopSphere: Cross-Service Verification Script
-- Run in MySQL Workbench to verify all 4 databases exist and are healthy.
-- =====================================================================
SHOW DATABASES LIKE '%db';

SELECT 'productdb.products' AS table_name, COUNT(*) AS row_count FROM productdb.products
UNION ALL
SELECT 'userdb.users', COUNT(*) FROM userdb.users
UNION ALL
SELECT 'orderdb.orders', COUNT(*) FROM orderdb.orders
UNION ALL
SELECT 'orderdb.order_items', COUNT(*) FROM orderdb.order_items
UNION ALL
SELECT 'paymentdb.payments', COUNT(*) FROM paymentdb.payments;
