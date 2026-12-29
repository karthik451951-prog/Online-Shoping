# ShopSphere Testing & Verification Report

## Automated Test Suite Included in Repository

| Microservice | Test File | Scenarios Covered |
| --- | --- | --- |
| **Discovery Server** | `DiscoveryServerApplicationTests.java` | Spring context load sanity check |
| **API Gateway** | `ApiGatewayRouteAndAuthTests.java` | All 5 routes configured, public vs protected rules, missing JWT returns `401`, valid JWT forwards `X-User-Role` & `X-User-Id` |
| **Product Service** | `ProductServiceImplTest.java`, `ProductControllerIntegrationTest.java` | Create, list paged, get missing (`404`), update, delete, negative price rejected, negative stock rejected, insufficient stock conflict, anonymous blocked (`401`), admin create (`201`) |
| **User Service** | `UserServiceImplTest.java`, `AuthControllerIntegrationTest.java` | Registration hashes password with BCrypt, assigns `CUSTOMER`, rejects duplicate email, login issues valid JWT, rejects wrong password, unauthorized `/api/users/me` returns `401`, password never exposed in JSON |
| **Order Service** | `OrderServiceImplTest.java` | Multi-product order succeeds, computes authoritative total, simulated payment failure triggers stock restoration, insufficient stock rejected, invalid product rejected, invalid quantity rejected, cancel restores stock exactly once |
| **Payment Service** | `PaymentServiceImplTest.java` | Successful simulated payment generates `TXN-` ref, `simulateFailure=true` records `FAILED`, duplicate payment for same `orderId` rejected, missing order lookup throws `404` |

## Environment Execution Notice (Honest Status)
During project generation on this Windows machine:
- Installed tools detected: **Java `1.8.0_341`**, **Git `2.51.0`**, **Node.js**, **Python `3.12`**.
- **NOT installed in this environment:** **JDK 21**, **Apache Maven (`mvn`)**, **MySQL 8.x**, and **Docker / Docker Compose**.

Therefore:
- Maven builds (`mvn clean test`), live MySQL database execution, live HTTP API calls, and `docker compose up --build` **were NOT executed here** and are **NOT claimed as passing**.
- Static validations **actually executed and passed** in this environment:
  - `node --check` on all 5 frontend JS files (`config.js`, `auth.js`, `api.js`, `cart.js`, `ui.js`): **PASSED** (exit code `0`)
  - Python validation script (`validate_project.py`): **PASSED** (exit code `0`)
    - 6 `pom.xml` files: valid XML, Java 21, Spring Boot 3.3.5 / Spring Cloud 2023.0.3, `api-gateway` confirmed free of `spring-boot-starter-web`
    - 2 Postman JSON files: valid JSON
    - 109 Java files: package-to-directory match, public type-to-filename match, no deprecated JJWT API calls
    - 6 Dockerfiles: multi-stage `eclipse-temurin:21` builds with health checks
    - 8 HTML pages: all local JS/CSS/HTML references resolve to existing files
    - 11 YAML files (10 `application.yml` + `docker-compose.yml`): parsed cleanly via PyYAML
    - 167 total workspace files generated (including 6 SQL scripts and 8 documentation files)

## How to Execute the Full Test Suite Locally
Once JDK 21 and Maven 3.9+ are installed:

```bash
cd backend/discovery-server && mvn test
cd ../api-gateway && mvn test
cd ../product-service && mvn test
cd ../user-service && mvn test
cd ../payment-service && mvn test
cd ../order-service && mvn test
```

All business service tests use an **in-memory H2 database (MySQL compatibility mode)** in `src/test/resources/application.yml`, so unit & MockMvc tests run cleanly without needing MySQL started!
