# Docker Guide for ShopSphere

## Prerequisites
- Install Docker Desktop (Windows / macOS) or Docker Engine + Compose v2 (Linux).
- Copy `.env.example` to `.env` in the repository root and update secrets.

## Common Commands

```bash
# Build and start all services (MySQL 8, Eureka, 4 Business Services, API Gateway, Frontend)
docker compose up --build

# Start in detached (background) mode
docker compose up --build -d

# Check container status and health
docker compose ps

# Follow logs for all services
docker compose logs -f

# Follow logs for one service
docker compose logs -f order-service

# Stop containers (preserves MySQL data volume)
docker compose down

# Stop containers AND delete MySQL volume (clean slate)
docker compose down -v
```

## Service URLs
- Storefront Frontend: http://localhost:3000
- API Gateway: http://localhost:8080
- Eureka Dashboard: http://localhost:8761
- Product Service: http://localhost:8081/swagger-ui.html
- User Service: http://localhost:8082/swagger-ui.html
- Order Service: http://localhost:8083/swagger-ui.html
- Payment Service: http://localhost:8084/swagger-ui.html
