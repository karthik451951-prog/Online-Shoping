# ShopSphere Architecture

## 1. High-Level Microservices Diagram

```mermaid
flowchart TB
    Client["Browser Storefront & Admin UI\n(HTML5 / CSS3 / JS / Chart.js)"]
    Postman["Postman / External API Clients"]

    subgraph Edge["Edge & Discovery Layer"]
        GW["API Gateway :8080\n(Spring Cloud Gateway / WebFlux)\nCORS • JWT Filter • Logging • Correlation ID"]
        Eureka["Eureka Discovery Server :8761\n(Service Registry & Health Checks)"]
    end

    subgraph Services["Business Microservices Layer"]
        PS["Product Service :8081\nCatalogue & Atomic Inventory"]
        US["User Service :8082\nAuth, JWT & RBAC"]
        OS["Order Service :8083\nOrder Orchestrator (OpenFeign + Resilience4j)"]
        PayS["Payment Service :8084\nDeterministic Payment Simulator"]
    end

    subgraph Databases["Database-per-Service (MySQL 8.x)"]
        PDB[("productdb\n(products)")]
        UDB[("userdb\n(users)")]
        ODB[("orderdb\n(orders, order_items)")]
        PayDB[("paymentdb\n(payments)")]
    end

    Client --> GW
    Postman --> GW
    GW -->|Route Lookup| Eureka
    GW -->|/api/products/**| PS
    GW -->|/api/auth/** & /api/users/**| US
    GW -->|/api/orders/**| OS
    GW -->|/api/payments/**| PayS

    PS -.Register.-> Eureka
    US -.Register.-> Eureka
    OS -.Register.-> Eureka
    PayS -.Register.-> Eureka
    GW -.Register.-> Eureka

    OS -->|OpenFeign + CircuitBreaker| PS
    OS -->|OpenFeign + CircuitBreaker| PayS

    PS --> PDB
    US --> UDB
    OS --> ODB
    PayS --> PayDB
```

---

## 2. End-to-End Request Flow (Placing an Order)

```mermaid
sequenceDiagram
    actor User
    participant UI as Frontend
    participant GW as API Gateway (8080)
    participant OS as Order Service (8083)
    participant PS as Product Service (8081)
    participant Pay as Payment Service (8084)

    User->>UI: Click "Place Order"
    UI->>GW: POST /api/orders (Bearer JWT + idempotencyKey)
    GW->>GW: Attach X-Correlation-Id & Validate JWT
    GW->>OS: Forward request + X-User-* headers
    OS->>OS: Check idempotencyKey in orderdb
    OS->>PS: GET /api/products/{id} (OpenFeign)
    PS-->>OS: Authoritative price & stock
    OS->>PS: PUT /api/products/{id}/inventory/reduce
    PS-->>OS: Stock reserved atomically
    OS->>OS: Save Order (status=CONFIRMED) in orderdb
    OS->>Pay: POST /api/payments/process (OpenFeign)
    alt Simulated Payment SUCCESS
        Pay-->>OS: status=SUCCESS, txnRef=TXN-...
        OS->>OS: Update Order status=PAID
        OS-->>GW: 201 Created (OrderResponse)
    else Simulated Payment FAILED or Payment Service Down
        Pay-->>OS: status=FAILED (or Circuit Breaker Fallback)
        OS->>PS: PUT /api/products/{id}/inventory/restore
        OS->>OS: Update Order status=FAILED, stockRestored=true
        OS-->>GW: 201 Created (FAILED + compensated)
    end
    GW-->>UI: JSON Response + X-Correlation-Id
```

---

## 3. Security Architecture
1. **Password Storage:** `user-service` hashes every password with `BCryptPasswordEncoder(10)`. Passwords are never logged or included in `UserResponse`.
2. **JWT Authentication:** Issued by `user-service` with HS256 (`JJWT 0.12.6`), carrying `sub` (email), `userId`, `role`, `fullName`, `iat`, and `exp`.
3. **Defense in Depth:** Both **API Gateway** and **each business service** validate JWT signatures and expiration independently.
4. **Header Sanitization:** Gateway removes any spoofed client `X-User-Id`, `X-User-Email`, `X-User-Role`, and `X-Internal-Service-Key` headers before forwarding.
5. **Internal Service Key:** `order-service` attaches `X-Internal-Service-Key` via `FeignAuthInterceptor` for inventory reservation/restoration and refund calls.

---

## 4. Distributed Consistency Strategy
Because ShopSphere uses **four independent MySQL databases**, it does **NOT** pretend to have a single ACID transaction across services. Instead, it uses:
- Local `@Transactional` boundaries inside each service.
- **Atomic conditional SQL updates** in `product-service` (`WHERE quantity >= :qty`).
- **Idempotency keys** on order placement (`idempotency_key` unique index).
- **Unique constraints** preventing duplicate payments per order (`payments.order_id` unique index).
- **Boolean guard flag** (`orders.stock_restored`) preventing duplicate stock restoration on cancel/failure.
- **Saga-style compensation** restoring inventory automatically if payment fails or downstream calls break.
- **Resilience4j Circuit Breaker & Retry** protecting `order-service` from cascading failures.
