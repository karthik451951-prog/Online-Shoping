package com.shopsphere.order.client;

import com.shopsphere.order.client.dto.ExternalPaymentRequest;
import com.shopsphere.order.client.dto.ExternalPaymentResponse;
import com.shopsphere.order.dto.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * OpenFeign declarative HTTP client for PAYMENT-SERVICE discovered via Eureka.
 */
@FeignClient(name = "PAYMENT-SERVICE")
public interface PaymentClient {

    @PostMapping("/api/payments/process")
    ApiResponse<ExternalPaymentResponse> processPayment(@RequestBody ExternalPaymentRequest request);

    @GetMapping("/api/payments/order/{orderId}")
    ApiResponse<ExternalPaymentResponse> getPaymentByOrderId(@PathVariable("orderId") Long orderId);

    @PostMapping("/api/payments/{id}/refund")
    ApiResponse<ExternalPaymentResponse> refundPayment(@PathVariable("id") Long paymentId);
}
