package com.shopsphere.payment.controller;

import com.shopsphere.payment.dto.ApiResponse;
import com.shopsphere.payment.dto.PaymentRequest;
import com.shopsphere.payment.dto.PaymentResponse;
import com.shopsphere.payment.dto.PaymentSummaryResponse;
import com.shopsphere.payment.entity.PaymentStatus;
import com.shopsphere.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "Payments", description = "Simulated payment processing APIs (no real card/UPI data collected)")
@SecurityRequirement(name = "bearerAuth")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/initiate")
    @Operation(summary = "Initiate a simulated payment record for an order")
    public ResponseEntity<ApiResponse<PaymentResponse>> initiatePayment(
            @Valid @RequestBody PaymentRequest request,
            Authentication auth
    ) {
        enforceUserOwnershipOrPrivileged(auth, request.getUserId());
        PaymentResponse response = paymentService.initiatePayment(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Payment initiated successfully.", response));
    }

    @PostMapping("/process")
    @Operation(summary = "Initiate and run the deterministic payment simulator for an order")
    public ResponseEntity<ApiResponse<PaymentResponse>> processPayment(
            @Valid @RequestBody PaymentRequest request,
            Authentication auth
    ) {
        enforceUserOwnershipOrPrivileged(auth, request.getUserId());
        PaymentResponse response = paymentService.processPayment(request);
        String msg = response.getPaymentStatus() == PaymentStatus.SUCCESS
                ? "Simulated payment completed successfully."
                : "Simulated payment failed: " + response.getFailureReason();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(msg, response));
    }

    @PostMapping("/{id}/simulate")
    @Operation(summary = "Finalize an INITIATED payment as SUCCESS or FAILED")
    public ResponseEntity<ApiResponse<PaymentResponse>> simulateOutcome(
            @PathVariable Long id,
            @RequestParam PaymentStatus outcome,
            Authentication auth
    ) {
        PaymentResponse existing = paymentService.getPaymentById(id);
        enforceUserOwnershipOrPrivileged(auth, existing.getUserId());
        PaymentResponse updated = paymentService.simulateOutcome(id, outcome);
        return ResponseEntity.ok(ApiResponse.ok("Payment outcome simulated.", updated));
    }

    @PostMapping("/{id}/refund")
    @PreAuthorize("hasAnyRole('ADMIN', 'INTERNAL')")
    @Operation(summary = "Refund a successful simulated payment (ADMIN / Order Service)")
    public ResponseEntity<ApiResponse<PaymentResponse>> refundPayment(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Payment refunded successfully.", paymentService.refundPayment(id)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get payment details by ID")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPaymentById(@PathVariable Long id, Authentication auth) {
        PaymentResponse payment = paymentService.getPaymentById(id);
        enforceUserOwnershipOrPrivileged(auth, payment.getUserId());
        return ResponseEntity.ok(ApiResponse.ok("Payment retrieved.", payment));
    }

    @GetMapping("/order/{orderId}")
    @Operation(summary = "Get payment details by order ID")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPaymentByOrderId(@PathVariable Long orderId, Authentication auth) {
        PaymentResponse payment = paymentService.getPaymentByOrderId(orderId);
        enforceUserOwnershipOrPrivileged(auth, payment.getUserId());
        return ResponseEntity.ok(ApiResponse.ok("Payment retrieved.", payment));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get payment history for a specific customer")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getPaymentsByUserId(@PathVariable Long userId, Authentication auth) {
        enforceUserOwnershipOrPrivileged(auth, userId);
        return ResponseEntity.ok(ApiResponse.ok("User payment history retrieved.", paymentService.getPaymentsByUserId(userId)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all payments across the platform (ADMIN)")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getAllPayments() {
        return ResponseEntity.ok(ApiResponse.ok("All payments retrieved.", paymentService.getAllPayments()));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get payment metrics and total revenue from SUCCESS payments (ADMIN)")
    public ResponseEntity<ApiResponse<PaymentSummaryResponse>> getSummary() {
        return ResponseEntity.ok(ApiResponse.ok("Payment summary retrieved.", paymentService.getPaymentSummary()));
    }

    private void enforceUserOwnershipOrPrivileged(Authentication auth, Long ownerUserId) {
        if (auth == null) {
            throw new AccessDeniedException("Authentication required.");
        }
        boolean privileged = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_INTERNAL"));
        if (privileged) {
            return;
        }
        Object creds = auth.getCredentials();
        Long currentUserId = creds != null ? Long.valueOf(String.valueOf(creds)) : null;
        if (currentUserId == null || !currentUserId.equals(ownerUserId)) {
            throw new AccessDeniedException("You can only access your own payment records.");
        }
    }
}
