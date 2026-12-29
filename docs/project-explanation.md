# ShopSphere — Beginner-Friendly Project Explanation

This document explains how ShopSphere works in simple, plain English so you can comfortably walk any interviewer or reviewer through your code.

## Why 6 Separate Spring Boot Apps?
Instead of one giant codebase (a **monolith**), ShopSphere splits responsibilities into focused services:
1. **Discovery Server (Eureka, 8761):** Acts like a live phone book. Every service checks in and says, "I'm alive at this address."
2. **API Gateway (8080):** The single front door. The website only talks to port `8080`. Gateway checks JWT tokens, handles CORS, logs requests, adds a tracking ID (`X-Correlation-Id`), and forwards calls to the right service.
3. **Product Service (8081):** Manages the store catalog and inventory numbers inside `productdb`.
4. **User Service (8082):** Manages signup, login, BCrypt password hashing, JWT token generation, and admin/customer roles inside `userdb`.
5. **Order Service (8083):** Coordinates checkout. It talks to Product Service (to check/reserve stock) and Payment Service (to process payment) using **OpenFeign** (clean Java interfaces instead of messy HTTP code).
6. **Payment Service (8084):** Runs a safe **simulated payment** (never asks for real card numbers or UPI PINs) and generates unique `TXN-...` references inside `paymentdb`.

## Layered Pattern Inside Each Service
Every business service follows the exact same clean separation:
- **`controller/`**: Receives HTTP requests, validates input (`@Valid`), returns proper HTTP status codes (`200`, `201`, `400`, `401`, `403`, `404`, `409`). **Zero business logic here!**
- **`service/` & `service/impl/`**: Holds all business rules, calculations, and transaction boundaries (`@Transactional`).
- **`repository/`**: Spring Data JPA interfaces that talk to MySQL without boilerplate SQL.
- **`entity/`**: Java classes mapped directly to database tables.
- **`dto/`**: Safe request/response objects (for example, `UserResponse` deliberately omits the password hash!).
- **`exception/`**: Custom exceptions + `GlobalExceptionHandler` turning errors into clean JSON messages.
- **`security/`**: JWT parsing and Spring Security rules.
- **`config/`**: Swagger/OpenAPI setup, correlation ID filter, and safe development seeders.
