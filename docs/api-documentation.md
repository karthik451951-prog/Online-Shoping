# ShopSphere API Documentation

All external calls should go through the **API Gateway** at `http://localhost:8080`.
Standard response wrapper:
```json
{
  "success": true,
  "message": "Human readable message",
  "data": { ... },
  "timestamp": "2026-12-27T14:00:00Z"
}
```

## Authentication & User Service (`/api/auth/**`, `/api/users/**`)
| Method | Endpoint | Auth | Description |
| :---: | --- | --- | --- |
| `POST` | `/api/auth/register` | Public | Register a new `CUSTOMER` account |
| `POST` | `/api/auth/login` | Public | Authenticate and receive JWT token |
| `GET` | `/api/users/me` | JWT | Get logged-in user's profile |
| `PUT` | `/api/users/me` | JWT | Update logged-in user's profile |
| `GET` | `/api/users` | ADMIN | List all registered users |
| `GET` | `/api/users/{id}` | Owner/ADMIN | Get user by ID |
| `PUT` | `/api/users/{id}` | Owner/ADMIN | Update user profile |
| `PATCH` | `/api/users/{id}/role?role=ADMIN` | ADMIN | Change user role |
| `DELETE` | `/api/users/{id}` | ADMIN | Delete user account |

## Product Service (`/api/products/**`)
| Method | Endpoint | Auth | Description |
| :---: | --- | --- | --- |
| `GET` | `/api/products` | Public | List products (`search`, `category`, `minPrice`, `maxPrice`, `page`, `size`, `sortBy`, `sortDir`) |
| `GET` | `/api/products/categories` | Public | Distinct active categories |
| `GET` | `/api/products/{id}` | Public | Product details by ID |
| `GET` | `/api/products/{id}/stock?quantity=1` | Public | Check stock availability |
| `GET` | `/api/products/low-stock?threshold=10` | ADMIN | Low-stock alerts |
| `POST` | `/api/products` | ADMIN | Create product |
| `PUT` | `/api/products/{id}` | ADMIN | Update product |
| `DELETE` | `/api/products/{id}` | ADMIN | Delete product |
| `PUT` | `/api/products/{id}/inventory` | ADMIN | Set exact stock quantity |
| `PUT` | `/api/products/{id}/inventory/reduce?quantity=N` | ADMIN / Internal | Atomically reduce stock |
| `PUT` | `/api/products/{id}/inventory/restore?quantity=N` | ADMIN / Internal | Restore stock |
| `PATCH` | `/api/products/{id}/status?active=true` | ADMIN | Activate/deactivate product |

## Order Service (`/api/orders/**`)
| Method | Endpoint | Auth | Description |
| :---: | --- | --- | --- |
| `POST` | `/api/orders` | JWT | Place multi-item order (validates stock, reserves inventory, triggers simulated payment) |
| `GET` | `/api/orders/my` | JWT | Current user's order history |
| `GET` | `/api/orders/{id}` | Owner/ADMIN | Order details by ID |
| `GET` | `/api/orders/user/{userId}` | Owner/ADMIN | Orders for a specific customer |
| `POST` | `/api/orders/{id}/cancel` | Owner/ADMIN | Cancel eligible order & restore stock once |
| `GET` | `/api/orders` | ADMIN | List all orders |
| `GET` | `/api/orders/summary` | ADMIN | Order counts grouped by status |
| `PATCH` | `/api/orders/{id}/status?status=SHIPPED` | ADMIN | Update order status |

## Payment Service (`/api/payments/**`)
| Method | Endpoint | Auth | Description |
| :---: | --- | --- | --- |
| `POST` | `/api/payments/initiate` | JWT / Internal | Create an `INITIATED` payment record |
| `POST` | `/api/payments/process` | JWT / Internal | Initiate and run deterministic simulator |
| `POST` | `/api/payments/{id}/simulate?outcome=SUCCESS` | Owner/ADMIN | Finalize an `INITIATED` payment |
| `POST` | `/api/payments/{id}/refund` | ADMIN / Internal | Refund a `SUCCESS` payment |
| `GET` | `/api/payments/{id}` | Owner/ADMIN | Payment by ID |
| `GET` | `/api/payments/order/{orderId}` | Owner/ADMIN/Internal | Payment by Order ID |
| `GET` | `/api/payments/user/{userId}` | Owner/ADMIN | Customer payment history |
| `GET` | `/api/payments` | ADMIN | All payments history |
| `GET` | `/api/payments/summary` | ADMIN | Revenue from `SUCCESS` payments & counts |
