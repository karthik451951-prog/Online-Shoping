package com.shopsphere.order.controller;

import com.shopsphere.order.dto.ApiResponse;
import com.shopsphere.order.dto.CreateOrderRequest;
import com.shopsphere.order.dto.OrderResponse;
import com.shopsphere.order.entity.OrderStatus;
import com.shopsphere.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Orders", description = "Order placement, tracking, cancellation, and status management")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @Operation(summary = "Place a new order (validates stock, reduces inventory, runs simulated payment)")
    public ResponseEntity<ApiResponse<OrderResponse>> placeOrder(
            @Valid @RequestBody CreateOrderRequest request,
            Authentication auth
    ) {
        Long userId = isAdmin(auth) && request.getUserId() != null ? request.getUserId() : extractUserId(auth);
        OrderResponse order = orderService.placeOrder(request, userId);
        String msg = order.getStatus() == OrderStatus.PAID
                ? "Order placed and paid successfully."
                : "Order created with status " + order.getStatus() + ". Stock was compensated if payment failed.";
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(msg, order));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "View all orders across the platform (ADMIN)")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getAllOrders() {
        return ResponseEntity.ok(ApiResponse.ok("Orders retrieved successfully.", orderService.getAllOrders()));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get order count summary grouped by status (ADMIN)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOrderSummary() {
        return ResponseEntity.ok(ApiResponse.ok("Order summary retrieved.", orderService.getOrderSummary()));
    }

    @GetMapping("/my")
    @Operation(summary = "View orders belonging to the currently logged-in customer")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getMyOrders(Authentication auth) {
        Long userId = extractUserId(auth);
        return ResponseEntity.ok(ApiResponse.ok("Your orders retrieved.", orderService.getOrdersByUserId(userId, userId, isAdmin(auth))));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "View orders for a specific customer (Owner or ADMIN)")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getOrdersByUserId(@PathVariable Long userId, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("Customer orders retrieved.",
                orderService.getOrdersByUserId(userId, extractUserId(auth), isAdmin(auth))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "View order details by ID (Owner or ADMIN)")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrderById(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("Order retrieved.",
                orderService.getOrderById(id, extractUserId(auth), isAdmin(auth))));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update order status (ADMIN)")
    public ResponseEntity<ApiResponse<OrderResponse>> updateOrderStatus(
            @PathVariable Long id,
            @RequestParam OrderStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Order status updated.", orderService.updateOrderStatus(id, status)));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel an eligible order and restore inventory once")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelOrder(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("Order cancelled and stock restored.",
                orderService.cancelOrder(id, extractUserId(auth), isAdmin(auth))));
    }

    private Long extractUserId(Authentication auth) {
        if (auth == null || auth.getCredentials() == null) {
            return null;
        }
        return Long.valueOf(String.valueOf(auth.getCredentials()));
    }

    private boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
