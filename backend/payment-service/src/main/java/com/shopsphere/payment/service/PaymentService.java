package com.shopsphere.payment.service;

import com.shopsphere.payment.dto.PaymentRequest;
import com.shopsphere.payment.dto.PaymentResponse;
import com.shopsphere.payment.dto.PaymentSummaryResponse;
import com.shopsphere.payment.entity.PaymentStatus;

import java.util.List;

public interface PaymentService {

    PaymentResponse initiatePayment(PaymentRequest request);

    PaymentResponse processPayment(PaymentRequest request);

    PaymentResponse simulateOutcome(Long paymentId, PaymentStatus outcome);

    PaymentResponse refundPayment(Long paymentId);

    PaymentResponse getPaymentById(Long id);

    PaymentResponse getPaymentByOrderId(Long orderId);

    List<PaymentResponse> getPaymentsByUserId(Long userId);

    List<PaymentResponse> getAllPayments();

    PaymentSummaryResponse getPaymentSummary();
}
