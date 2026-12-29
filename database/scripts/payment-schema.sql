-- =====================================================================
-- ShopSphere: Payment Service Schema (paymentdb)
-- Learning simulation only — NEVER store real card numbers, CVV, or UPI PINs.
-- UNIQUE constraint on order_id enforces one payment record per order.
-- =====================================================================
USE paymentdb;

CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    amount DECIMAL(12, 2) NOT NULL CHECK (amount > 0),
    payment_method ENUM('COD', 'UPI_SIMULATED', 'CARD_SIMULATED') NOT NULL,
    transaction_reference VARCHAR(64) NOT NULL,
    payment_status ENUM('INITIATED', 'SUCCESS', 'FAILED', 'REFUNDED') NOT NULL DEFAULT 'INITIATED',
    failure_reason VARCHAR(255) NULL,
    payment_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_payments_order_id (order_id),
    UNIQUE KEY uk_payments_txn_ref (transaction_reference),
    INDEX idx_payments_user_id (user_id),
    INDEX idx_payments_status (payment_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Verification query
SELECT payment_status, COUNT(*) AS tx_count, SUM(amount) AS total_amount
FROM payments
GROUP BY payment_status;
