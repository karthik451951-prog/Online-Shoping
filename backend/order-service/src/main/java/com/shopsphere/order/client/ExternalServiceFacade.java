package com.shopsphere.order.client;

import com.shopsphere.order.client.dto.ExternalPaymentRequest;
import com.shopsphere.order.client.dto.ExternalPaymentResponse;
import com.shopsphere.order.client.dto.ExternalProductDto;
import com.shopsphere.order.dto.ApiResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Wraps OpenFeign calls with Resilience4j Circuit Breaker & Retry so Order Service
 * degrades gracefully if Product Service or Payment Service is temporarily unavailable.
 */
@Component
public class ExternalServiceFacade {

    private static final Logger log = LoggerFactory.getLogger(ExternalServiceFacade.class);

    private final ProductClient productClient;
    private final PaymentClient paymentClient;

    public ExternalServiceFacade(ProductClient productClient, PaymentClient paymentClient) {
        this.productClient = productClient;
        this.paymentClient = paymentClient;
    }

    @CircuitBreaker(name = "productService")
    @Retry(name = "productService")
    public ApiResponse<ExternalProductDto> getProductById(Long productId) {
        return productClient.getProductById(productId);
    }

    @CircuitBreaker(name = "productService")
    public ApiResponse<ExternalProductDto> reduceStock(Long productId, int quantity) {
        return productClient.reduceStock(productId, quantity);
    }

    @CircuitBreaker(name = "productService")
    @Retry(name = "productService")
    public ApiResponse<ExternalProductDto> restoreStock(Long productId, int quantity) {
        return productClient.restoreStock(productId, quantity);
    }

    @CircuitBreaker(name = "paymentService", fallbackMethod = "paymentFallback")
    public ApiResponse<ExternalPaymentResponse> processPayment(ExternalPaymentRequest request) {
        return paymentClient.processPayment(request);
    }

    public ApiResponse<ExternalPaymentResponse> getPaymentByOrderId(Long orderId) {
        return paymentClient.getPaymentByOrderId(orderId);
    }

    public ApiResponse<ExternalPaymentResponse> refundPayment(Long paymentId) {
        return paymentClient.refundPayment(paymentId);
    }

    /**
     * Fallback executed when Payment Service is down or the circuit breaker is OPEN.
     * Returns a FAILED response so Order Service can trigger stock compensation cleanly.
     */
    @SuppressWarnings("unused")
    private ApiResponse<ExternalPaymentResponse> paymentFallback(ExternalPaymentRequest request, Throwable cause) {
        log.error("Payment Service fallback triggered for orderId={}: {}", request.getOrderId(), cause.getMessage());
        ExternalPaymentResponse failed = new ExternalPaymentResponse();
        failed.setOrderId(request.getOrderId());
        failed.setAmount(request.getAmount());
        failed.setPaymentMethod(request.getPaymentMethod());
        failed.setPaymentStatus("FAILED");
        failed.setFailureReason("Payment Service temporarily unavailable.");
        return ApiResponse.ok("Payment Service fallback", failed);
    }
}
