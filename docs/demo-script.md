# ShopSphere — Company Demonstration Script (10–12 Minutes)

Follow this exact sequence to deliver a crisp, confident technical demo.

## Pre-Demo Checklist
- Start stack via `docker compose up --build -d` (or run all 6 Spring Boot services locally + MySQL 8).
- Wait ~45 seconds until `docker compose ps` shows all services `healthy`.
- Open browser tabs for:
  1. `http://localhost:8761` (Eureka Dashboard)
  2. `http://localhost:3000` (ShopSphere Frontend)
  3. `http://localhost:8080/swagger-ui.html` (Gateway Swagger UI)
- Open **Postman** with `ShopSphere.postman_collection.json` and `ShopSphere Local Environment`.

---

## Live Demo Steps

1. **Eureka Discovery Dashboard (`http://localhost:8761`)**
   - Point out all registered services: `API-GATEWAY`, `PRODUCT-SERVICE`, `USER-SERVICE`, `ORDER-SERVICE`, `PAYMENT-SERVICE`.
   - Explain: *"Services discover each other by logical name rather than hardcoded hostnames."*

2. **Create a Product via Postman**
   - Run `1. Authentication -> Login Admin` (auto-saves `adminJwtToken`).
   - Run `6. Admin APIs -> Admin - Add New Product` (show `201 Created`).
   - Also run `Admin - Negative Price Product` to show Bean Validation returning `400 Bad Request`.

3. **Show Product Live on Frontend**
   - Refresh `http://localhost:3000/products.html` and search for `"Smart Speaker"`.
   - Highlight category filtering, price range filtering, sorting, and pagination.

4. **Customer Registration**
   - Click **Sign In** → **Create Account** tab on `login.html`.
   - Register a customer account (explain password is encrypted with **BCrypt** and role is always forced to `CUSTOMER`).

5. **Customer Login**
   - Log out and log back in with the new account.

6. **JWT Authentication Proof**
   - In Postman, run `2. User APIs -> Unauthorized Profile Request` (no token → `401 Unauthorized`).
   - Run `Get My Profile` with `Bearer {{jwtToken}}` (`200 OK`, password field absent!).

7. **Shopping Cart**
   - Add two products from the storefront.
   - Open `cart.html`, update quantity, click **Verify Live Stock** (calls `GET /api/products/{id}/stock`).

8. **Order Placement**
   - Click **Proceed to Checkout**, enter address, select **UPI (Simulated)**, click **Place Order**.
   - Show the generated `ORD-...` number and `TXN-...` transaction reference.

9. **Payment Simulation (Success & Failure Compensation)**
   - Briefly show a second checkout with **"Simulate payment failure"** checked: Order becomes `FAILED` and stock is **automatically restored**.

10. **Verify Updated Inventory**
    - Open the ordered product's details page (or `GET /api/products/{id}`) and confirm stock decreased after the paid order (and did NOT decrease after the failed simulated payment).

11. **Customer Order History**
    - Open `dashboard.html` → view **My Orders** → click **Details** modal.

12. **Admin Dashboard & Chart.js Analytics**
    - Sign in as Admin (`admin.html`).
    - Show live KPIs (**Total Users**, **Total Products**, **Total Orders**, **Revenue from SUCCESS payments**).
    - Show Doughnut chart (Orders by Status), Bar chart (Inventory by Category), Low-Stock Alerts, and Payment History.

13. **Docker Containers Running**
    - Run `docker compose ps` in terminal to show all containers healthy on the isolated `shopsphere-net` network.
