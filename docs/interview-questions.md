# ShopSphere — 35 Technical Interview Questions & Answers

All answers are written in simple, plain English and directly reference ShopSphere's actual source code.

---

### 1. What is microservices architecture?
Microservices break a large application into small, independent apps organized around business capabilities. In ShopSphere, Products, Users, Orders, and Payments are each separate Spring Boot apps with their own database.

### 2. What is the difference between a monolith and microservices?
A monolith puts all code and database tables into one deployable application. Microservices split them apart so each service can be built, scaled, updated, and deployed independently.

### 3. Why does ShopSphere use a separate database for each microservice?
To maintain loose coupling ("database-per-service"). `productdb`, `userdb`, `orderdb`, and `paymentdb` have zero cross-database foreign keys, so one service changing its table schema never breaks another service.

### 4. What is a REST API?
A style of building web APIs over HTTP using standard methods (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`), clear URLs like `/api/products/{id}`, JSON payloads, and meaningful HTTP status codes (`200`, `201`, `400`, `401`, `403`, `404`, `409`).

### 5. What is Spring Boot and why did you use it?
Spring Boot removes manual Spring setup using auto-configuration, starter dependencies (like `spring-boot-starter-web`), and an embedded Tomcat/Netty server so each microservice runs as a standalone JAR.

### 6. What are IoC (Inversion of Control) and Dependency Injection (DI)?
Instead of writing `new ProductServiceImpl()` ourselves, Spring's IoC container creates and manages objects ("beans") and injects them through constructors (constructor injection), making code easier to test with Mockito.

### 7. Why did you use constructor injection instead of `@Autowired` field injection?
Constructor injection makes dependencies explicit and `final`, prevents `NullPointerException`s, and allows passing mock objects directly in unit tests (as seen in `OrderServiceImplTest` and `UserServiceImplTest`).

### 8. What is the Controller → Service → Repository pattern?
- **Controller** (`ProductController`): handles HTTP input/output and validation.
- **Service** (`ProductServiceImpl`): holds business logic and `@Transactional` boundaries.
- **Repository** (`ProductRepository`): talks to the database via Spring Data JPA.

### 9. What is the difference between an Entity and a DTO?
An **Entity** (like `User.java`) mirrors a database table. A **DTO** (like `UserResponse.java`) controls what goes over the network. Using DTOs keeps internal fields like the BCrypt `password` hash from ever leaking in API responses.

### 10. What is JPA and how does Hibernate relate to it?
**JPA** (Jakarta Persistence API) is the Java specification for mapping objects to database rows. **Hibernate** is the actual implementation Spring Data JPA uses under the hood to generate SQL queries and manage entities.

### 11. Why do you use `BigDecimal` instead of `double` for product prices?
`double` uses binary floating-point arithmetic, which causes subtle rounding errors like `0.1 + 0.2 = 0.30000000000000004`. `BigDecimal` with `DECIMAL(12,2)` stores exact decimal money values.

### 12. How do you prevent negative product prices or negative stock?
Two layers of protection: Jakarta Bean Validation (`@DecimalMin("0.01")`, `@Min(0)`) on `ProductRequest`, explicit checks in `ProductServiceImpl`, **plus** an atomic conditional SQL update in `ProductRepository.reduceStockAtomically()` (`WHERE p.quantity >= :qty`) and SQL `CHECK` constraints.

### 13. What is `@Modifying(clearAutomatically = true, flushAutomatically = true)`?
Bulk JPQL `UPDATE` queries bypass Hibernate's first-level cache. Setting `clearAutomatically = true` clears stale cached entities so the next `findById()` reads the exact updated stock count from MySQL.

### 14. What is Netflix Eureka Discovery Server?
Eureka (port `8761`) acts like a dynamic service registry. Every microservice registers its name and location on startup and sends periodic heartbeats, allowing other services to look it up by name (`PRODUCT-SERVICE`).

### 15. What is Spring Cloud API Gateway?
API Gateway (port `8080`) is the single entry point for the frontend and Postman. It routes `/api/products/**`, `/api/users/**`, `/api/auth/**`, `/api/orders/**`, and `/api/payments/**` to backend services via Eureka, handles CORS, logs latency, attaches correlation IDs, and validates JWTs.

### 16. Why doesn't `api-gateway` include `spring-boot-starter-web`?
Spring Cloud Gateway is built on reactive **Spring WebFlux** (Netty). Including `spring-boot-starter-web` (Servlet/Tomcat) causes a conflict at startup.

### 17. How does OpenFeign work?
OpenFeign lets `order-service` call `PRODUCT-SERVICE` and `PAYMENT-SERVICE` using clean annotated Java interfaces (`ProductClient`, `PaymentClient`) instead of writing verbose `RestTemplate`/`WebClient` boilerplate.

### 18. How do you pass JWT and Correlation IDs between microservices?
`FeignAuthInterceptor` inside `order-service` implements `RequestInterceptor` and automatically attaches `X-Internal-Service-Key`, `X-Correlation-Id`, and the caller's `Authorization` header on every outbound Feign call.

### 19. What is a Correlation ID and why is it useful?
A unique UUID (`X-Correlation-Id`) created at the API Gateway and stored in SLF4J `MDC` across every service. When debugging an error, you can search logs for one correlation ID and see the full journey across Gateway → Order → Product → Payment.

### 20. What is JWT (JSON Web Token)?
A signed, stateless token made of three Base64URL parts: **Header**, **Payload** (claims like `sub`, `userId`, `role`, `exp`), and **Signature** (HS256 using `JWT_SECRET`). The server verifies the signature without storing sessions in memory.

### 21. Why is BCrypt used for passwords instead of encryption or MD5?
BCrypt is a one-way adaptive **hashing** algorithm with a built-in random salt. It intentionally runs slowly to resist brute-force attacks, and even two users with the same password get different hashes.

### 22. How does role-based authorization (`CUSTOMER` vs `ADMIN`) work?
`JwtAuthenticationFilter` converts the JWT's `role` claim into a Spring Security authority (`ROLE_CUSTOMER` or `ROLE_ADMIN`). Endpoints restrict access using `SecurityConfig` matchers and `@PreAuthorize("hasRole('ADMIN')")`.

### 23. Can a user make themselves `ADMIN` during signup?
No. `RegisterRequest` does not expose a `role` field, and `UserServiceImpl.register()` always forces `user.setRole(Role.CUSTOMER)`.

### 24. Why is there NO single ACID transaction across Order, Product, and Payment services?
Each service owns an independent MySQL database (`orderdb`, `productdb`, `paymentdb`). Standard `@Transactional` only wraps one database connection. ShopSphere uses **Saga-style compensation** instead of claiming fake distributed atomicity.

### 25. Walk through your compensation logic when payment fails.
In `OrderServiceImpl.placeOrder()`, stock is reduced first, the order is saved as `CONFIRMED`, and `payment-service` is called. If payment returns `FAILED` (or Payment Service is offline), `OrderServiceImpl` calls `restoreStock()` on `product-service`, marks `stockRestored = true`, and saves the order as `FAILED`.

### 26. How do you prevent duplicate stock restoration on order cancellation?
Every `Order` has a `stock_restored` boolean flag. `cancelOrder()` only calls `restoreStock()` if `stockRestored` is `false`, then flips it to `true`. Cancelling an already-cancelled order throws `400 Bad Request`.

### 27. How do you prevent duplicate orders and duplicate payments?
- **Orders:** optional `idempotency_key` with a database `UNIQUE` constraint returns the original order on retried requests.
- **Payments:** `payments.order_id` has a database `UNIQUE` constraint, and `initiatePayment()` throws `DuplicatePaymentException` (`409 Conflict`) if a payment already exists for that order.

### 28. What is a Resilience4j Circuit Breaker?
If a downstream service like `payment-service` keeps failing, the circuit breaker trips `OPEN` and stops hammering it for 15 seconds, calling `paymentFallback()` instead so `order-service` stays responsive and compensates stock cleanly.

### 29. Why do you store `productNameSnapshot` and `unitPrice` in `order_items`?
If an admin renames a product or changes its price next month, old customer orders must still show the exact name and price the customer originally paid.

### 30. Why does ShopSphere's payment simulator never collect card numbers or CVV?
Real payment handling requires PCI-DSS compliance and certified gateways. ShopSphere intentionally uses a safe, configurable deterministic simulator (`DETERMINISTIC`, `ALWAYS_SUCCESS`, `ALWAYS_FAIL`) with zero real financial credentials.

### 31. What is Docker and why use multi-stage Dockerfiles?
Docker packages an app and its runtime into a portable container. Our multi-stage Dockerfiles compile with a full Maven + JDK 21 image (`build` stage), then copy only the tiny `.jar` into a slim `eclipse-temurin:21-jre-alpine` image for faster, safer deployment.

### 32. How do Docker Compose health checks help startup order?
Microservices depend on MySQL and Eureka being *ready*, not just *started*. Using `depends_on: condition: service_healthy` ensures services wait until `mysqladmin ping` and `/actuator/health` succeed before booting.

### 33. What is the difference between Unit Testing and Integration Testing?
- **Unit Tests** (e.g., `OrderServiceImplTest`, `ProductServiceImplTest`) mock dependencies using Mockito to test business logic quickly in isolation.
- **Integration Tests** (e.g., `ProductControllerIntegrationTest`, `AuthControllerIntegrationTest`) boot the Spring context with `MockMvc` and an in-memory H2 database to test routing, validation, security, and JSON serialization end-to-end.

### 34. What is Spring Boot Actuator?
Actuator adds production-ready endpoints like `/actuator/health`, `/actuator/info`, and `/actuator/metrics` so Docker, monitoring tools, and developers can verify service health live.

### 35. How would you scale ShopSphere if traffic grew 10×?
Run multiple instances of `product-service`, `order-service`, etc. behind Eureka so API Gateway's `lb://` load balancer spreads traffic automatically. Move secrets to a vault, add Redis caching for hot product pages, and consider asynchronous messaging (RabbitMQ/Kafka) for order events and email notifications.
