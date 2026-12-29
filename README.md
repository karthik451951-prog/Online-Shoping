# ShopSphere — Enterprise Online Shopping Microservices Platform

**Tagline:** *Smart Shopping. Seamless Experience.*

ShopSphere is a complete, full-stack e-commerce application built with **Java 21**, **Spring Boot 3.3.5**, **Spring Cloud 2023.0.3** (Netflix Eureka, Spring Cloud Gateway, OpenFeign, Resilience4j), **MySQL 8.x** (database-per-service), **JWT + BCrypt security**, **HTML5/CSS3/ES6+ JavaScript** storefront with **Chart.js** admin analytics, **Swagger/OpenAPI**, **Postman**, **JUnit 5/Mockito**, and **Docker Compose**.

---

## 1. Project Objectives
- Demonstrate real-world enterprise **microservices architecture** using Java Spring Boot.
- Enforce strict **database isolation** (four separate MySQL 8 databases with zero cross-database foreign keys).
- Secure REST APIs with stateless **JWT authentication**, **BCrypt password hashing**, and **role-based authorization** (`CUSTOMER`, `ADMIN`).
- Handle distributed consistency cleanly using **Saga-style compensation** and **idempotency** across Order, Product, and Payment services.
- Provide a commercial-grade, responsive web storefront and admin dashboard connected exclusively through the API Gateway.

---

## 2. Architecture Overview

| Service | Port | Responsibility | Database |
| --- | :---: | --- | --- |
| **Discovery Server (Eureka)** | `8761` | Service registration, heartbeats, discovery dashboard | None |
| **API Gateway** | `8080` | Single entry point, routing, CORS, JWT validation, correlation IDs | None |
| **Product Service** | `8081` | Catalogue CRUD, search/filter/pagination, atomic stock management | `productdb` |
| **User Service** | `8082` | Registration, login, JWT issuance, profiles, admin RBAC | `userdb` |
| **Order Service** | `8083` | Order orchestration via OpenFeign, Resilience4j, compensation | `orderdb` |
| **Payment Service** | `8084` | Deterministic simulated payments (COD/UPI/Card), duplicate prevention | `paymentdb` |
| **Frontend (Nginx / Live Server)** | `3000` | Responsive storefront, cart, checkout, customer & admin dashboards | — |

```mermaid
flowchart LR
    Browser["Web Frontend (HTML/CSS/JS)"] --> GW["API Gateway :8080"]
    GW --> Eureka["Eureka Discovery :8761"]
    GW --> PS["Product Service :8081"]
    GW --> US["User Service :8082"]
    GW --> OS["Order Service :8083"]
    GW --> PayS["Payment Service :8084"]

    OS -. OpenFeign + Resilience4j .-> PS
    OS -. OpenFeign + Resilience4j .-> PayS

    PS --> PDB[("productdb")]
    US --> UDB[("userdb")]
    OS --> ODB[("orderdb")]
    PayS --> PayDB[("paymentdb")]
```

---

## 3. Repository Folder Structure

```text
ShopSphere/
├── backend/
│   ├── discovery-server/    # Eureka Server (8761)
│   ├── api-gateway/         # Spring Cloud Gateway (8080)
│   ├── product-service/     # Catalogue & Inventory (8081)
│   ├── user-service/        # Auth & Users (8082)
│   ├── order-service/       # Orders & OpenFeign (8083)
│   └── payment-service/     # Simulated Payments (8084)
├── frontend/
│   ├── index.html           # Storefront Home
│   ├── products.html        # Catalogue with search/filter/sort/pagination
│   ├── product-details.html # Product details + live stock check
│   ├── cart.html            # Shopping cart + stock verification
│   ├── checkout.html        # Checkout + simulated payment
│   ├── login.html           # Sign In & Register
│   ├── dashboard.html       # Customer profile & orders
│   ├── admin.html           # Admin analytics (Chart.js) & CRUD
│   ├── css/styles.css
│   └── js/                  # config.js, api.js, auth.js, cart.js, ui.js
├── database/
│   ├── init/01-create-databases.sql
│   └── scripts/             # product, user, order, payment & verify SQL
├── postman/
│   ├── ShopSphere.postman_collection.json
│   └── ShopSphere.postman_environment.json
├── docs/                    # Architecture, DB, API, Testing, Demo, Interview Q&A
├── docker/                  # nginx.conf & Docker guide
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

---

## 4. Environment Setup

1. Copy `.env.example` to `.env`:
   ```bash
   cp .env.example .env
   ```
2. Update `MYSQL_ROOT_PASSWORD`, `DB_PASSWORD`, `JWT_SECRET` (minimum 32 characters), `INTERNAL_SERVICE_KEY`, and `ADMIN_PASSWORD`.
3. **Never commit `.env` to Git.** It is already ignored in `.gitignore`.

### Default Development Admin Account
On startup, `user-service` runs `AdminBootstrapRunner` which creates an `ADMIN` account (password hashed with BCrypt) if it does not already exist:
- Default Email: `admin@shopsphere.com` (override with `ADMIN_EMAIL`)
- Default Password: `Admin@123ChangeMe` (override with `ADMIN_PASSWORD`)
- Disable bootstrap in production with `ADMIN_BOOTSTRAP_ENABLED=false`.

---

## 5. Running Option A — Docker Compose (Recommended)

**Prerequisites:** Docker Desktop (with Docker Compose v2).

```bash
# Build and launch MySQL 8, Eureka, all 4 services, API Gateway, and Frontend
docker compose up --build

# Or run in background
docker compose up --build -d

# Inspect container status and logs
docker compose ps
docker compose logs -f order-service

# Stop services
docker compose down
```

---

## 6. Running Option B — Local Development

**Prerequisites:**
- Java **21 LTS** (`java -version`)
- Apache **Maven 3.9+** (`mvn -version`)
- **MySQL 8.x** + MySQL Workbench

### Step 1: Initialize MySQL Databases
Open `database/init/01-create-databases.sql` in MySQL Workbench and execute it. Optionally run the schema scripts inside `database/scripts/`.

### Step 2: Start Services in Order (separate terminals)
```bash
# 1. Discovery Server (8761)
cd backend/discovery-server && mvn spring-boot:run

# 2. Product Service (8081)
cd backend/product-service && mvn spring-boot:run

# 3. User Service (8082)
cd backend/user-service && mvn spring-boot:run

# 4. Payment Service (8084)
cd backend/payment-service && mvn spring-boot:run

# 5. Order Service (8083)
cd backend/order-service && mvn spring-boot:run

# 6. API Gateway (8080)
cd backend/api-gateway && mvn spring-boot:run
```

### Step 3: Run Automated Tests per Service
```bash
mvn test
```

### Step 4: Launch the Frontend
```bash
# Using Python (built-in)
cd frontend && python -m http.server 3000

# OR using VS Code Live Server on frontend/index.html
```
Open: `http://localhost:3000`

---

## 7. Key Dashboards & Documentation URLs

| Resource | URL |
| --- | --- |
| Storefront Web App | http://localhost:3000 |
| Eureka Discovery Dashboard | http://localhost:8761 |
| API Gateway Health | http://localhost:8080/actuator/health |
| API Gateway Swagger UI | http://localhost:8080/swagger-ui.html |
| Product Service Swagger UI | http://localhost:8081/swagger-ui.html |
| User Service Swagger UI | http://localhost:8082/swagger-ui.html |
| Order Service Swagger UI | http://localhost:8083/swagger-ui.html |
| Payment Service Swagger UI | http://localhost:8084/swagger-ui.html |

---

## 8. Postman Testing
Import both files from `postman/`:
1. `ShopSphere.postman_collection.json`
2. `ShopSphere.postman_environment.json`

Select **ShopSphere Local Environment** and run requests in order (`1. Authentication` → `3. Products` → `4. Orders` → `5. Payments` → `6. Admin`). Tokens and IDs save automatically.

---

## 9. Additional Documentation
- [Architecture & Request Flow](docs/architecture.md)
- [Database Design & ER Diagram](docs/database-design.md)
- [Complete API Documentation](docs/api-documentation.md)
- [Beginner-Friendly Project Explanation](docs/project-explanation.md)
- [Development Workflow](docs/development-workflow.md)
- [Testing & Verification Report](docs/testing-report.md)
- [Company Demonstration Script](docs/demo-script.md)
- [35 Technical Interview Questions & Answers](docs/interview-questions.md)

---

## 10. Troubleshooting
- **Frontend shows "Cannot reach API Gateway":** Confirm API Gateway (`8080`) and Eureka (`8761`) are running and all services show `UP` on `http://localhost:8761`.
- **`java.lang.UnsupportedClassVersionError`:** Ensure `JAVA_HOME` points to **JDK 21**, not JDK 8.
- **MySQL Access Denied:** Verify `DB_USERNAME` and `DB_PASSWORD` in `.env` match your local MySQL 8 installation.
- **503 Service Unavailable from Gateway:** Wait 10–30 seconds for newly started microservices to finish registering in Eureka.
- **Duplicate CORS errors:** Always access the backend via `http://localhost:8080` (API Gateway), never directly bypass it from the browser.

---

## 11. Screenshots Section
*Add screenshots after running locally:*
- `[ ]` Eureka Dashboard showing all 5 registered services
- `[ ]` ShopSphere Home Page & Product Catalogue
- `[ ]` Shopping Cart & Simulated Checkout Confirmation
- `[ ]` Customer Order History Dashboard
- `[ ]` Admin Dashboard with Chart.js Analytics
- `[ ]` Postman Collection Test Run
