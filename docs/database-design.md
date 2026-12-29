# ShopSphere Database Design

Each business microservice strictly owns its own MySQL 8 database. Cross-database foreign keys are intentionally forbidden so services stay loosely coupled and independently deployable.

## Entity Relationship Diagram

```mermaid
erDiagram
    USERS {
        BIGINT id PK
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR password "BCrypt hash"
        VARCHAR phone
        VARCHAR address
        ENUM role "CUSTOMER | ADMIN"
        DATETIME created_at
        DATETIME updated_at
    }

    PRODUCTS {
        BIGINT id PK
        VARCHAR name
        VARCHAR description
        VARCHAR category
        VARCHAR brand
        DECIMAL price "12,2"
        INT quantity "CHECK >= 0"
        VARCHAR image_url
        TINYINT active
        DATETIME created_at
        DATETIME updated_at
    }

    ORDERS {
        BIGINT id PK
        BIGINT user_id "Logical ref -> userdb.users.id"
        VARCHAR order_number UK
        DATETIME order_date
        DECIMAL total_amount "12,2"
        ENUM status "PENDING..FAILED"
        VARCHAR shipping_address
        VARCHAR payment_method
        VARCHAR payment_status
        VARCHAR transaction_reference
        VARCHAR idempotency_key UK
        TINYINT stock_restored
        DATETIME updated_at
    }

    ORDER_ITEMS {
        BIGINT id PK
        BIGINT order_id FK "-> orders.id (same DB)"
        BIGINT product_id "Logical ref -> productdb.products.id"
        VARCHAR product_name_snapshot
        INT quantity "CHECK > 0"
        DECIMAL unit_price "12,2"
        DECIMAL subtotal "12,2"
    }

    PAYMENTS {
        BIGINT id PK
        BIGINT order_id UK "Logical ref -> orderdb.orders.id"
        BIGINT user_id "Logical ref -> userdb.users.id"
        DECIMAL amount "12,2"
        ENUM payment_method "COD | UPI_SIMULATED | CARD_SIMULATED"
        VARCHAR transaction_reference UK
        ENUM payment_status "INITIATED | SUCCESS | FAILED | REFUNDED"
        VARCHAR failure_reason
        DATETIME payment_date
        DATETIME updated_at
    }

    ORDERS ||--|{ ORDER_ITEMS : contains
```

## Database Scripts
| File | Purpose |
| --- | --- |
| `database/init/01-create-databases.sql` | Creates `productdb`, `userdb`, `orderdb`, `paymentdb` |
| `database/scripts/product-schema.sql` | `products` table, indexes, and sample seed products |
| `database/scripts/user-schema.sql` | `users` table with unique email constraint and role index |
| `database/scripts/order-schema.sql` | `orders` & `order_items` tables with intra-DB foreign key |
| `database/scripts/payment-schema.sql` | `payments` table with unique `order_id` & `transaction_reference` |
| `database/scripts/verify-databases.sql` | Verification row-count query across all 4 DBs |

## Key Engineering Decisions
- **`DECIMAL(12,2)` / `BigDecimal`** for all monetary amounts to prevent floating-point rounding inaccuracies.
- **`product_name_snapshot` & `unit_price`** inside `order_items` preserve historical order accuracy even if a product is later renamed or repriced.
- **`UNIQUE(order_id)`** on `payments` prevents accidental double-charging of the same order.
- **`UNIQUE(idempotency_key)`** on `orders` prevents duplicate orders from retried client requests.
