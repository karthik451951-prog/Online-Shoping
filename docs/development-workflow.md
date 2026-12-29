# ShopSphere Development Workflow

## Recommended Git Branching & Commit Style
- `main` — stable demo-ready code
- `feature/<service>-<topic>` — focused feature work (e.g., `feature/order-compensation`)
- Commit format: `feat(order): add idempotency key check`, `fix(product): prevent negative stock`

## Step-by-Step Feature Development Flow
1. Update the service's **entity** and **SQL schema script** in `database/scripts/`.
2. Create or update **Request/Response DTOs** with Jakarta Bean Validation annotations.
3. Implement repository queries in `repository/`.
4. Implement business logic and transaction/compensation rules in `service/impl/`.
5. Expose REST endpoints in `controller/` with Swagger `@Operation` annotations.
6. Update security rules in `SecurityConfig` if the endpoint needs `ADMIN` or `CUSTOMER` access.
7. Add **JUnit 5 + Mockito** unit tests and Spring Boot integration tests.
8. Add the request to `postman/ShopSphere.postman_collection.json`.
9. Connect the frontend page via `Api.get/post/put/patch/delete` in `frontend/`.
10. Run `mvn test` inside each affected microservice and verify via Docker Compose.
