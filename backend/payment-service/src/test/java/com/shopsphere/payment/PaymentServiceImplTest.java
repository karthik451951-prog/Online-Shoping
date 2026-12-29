package com.shopsphere.payment;

import com.shopsphere.payment.dto.PaymentRequest;
import com.shopsphere.payment.dto.PaymentResponse;
import com.shopsphere.payment.entity.Payment;
import com.shopsphere.payment.entity.PaymentMethod;
import com.shopsphere.payment.entity.PaymentStatus;
import com.shopsphere.payment.exception.DuplicatePaymentException;
import com.shopsphere.payment.exception.ResourceNotFoundException;
import com.shopsphere.payment.repository.PaymentRepository;
import com.shopsphere.payment.service.impl.PaymentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    private PaymentServiceImpl paymentService;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentServiceImpl(paymentRepository, "DETERMINISTIC", new BigDecimal("500000"));
    }

    @Test
    void processPaymentSucceedsForValidOrder() {
        PaymentRequest req = buildRequest(10L, 1L, new BigDecimal("4999.00"), PaymentMethod.UPI_SIMULATED, false);

        Payment stored = new Payment();
        stored.setId(100L);
        stored.setOrderId(10L);
        stored.setUserId(1L);
        stored.setAmount(req.getAmount());
        stored.setPaymentMethod(req.getPaymentMethod());
        stored.setTransactionReference("TXN-TEST-001");
        stored.setPaymentStatus(PaymentStatus.INITIATED);

        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            if (p.getId() == null) p.setId(100L);
            return p;
        });
        when(paymentRepository.findById(100L)).thenReturn(Optional.of(stored));

        PaymentResponse res = paymentService.processPayment(req);

        assertEquals(PaymentStatus.SUCCESS, res.getPaymentStatus());
        assertNotNull(res.getTransactionReference());
        assertTrue(res.getTransactionReference().startsWith("TXN-"));
    }

    @Test
    void processPaymentFailsWhenSimulateFlagSet() {
        PaymentRequest req = buildRequest(11L, 1L, new BigDecimal("1999.00"), PaymentMethod.CARD_SIMULATED, true);

        Payment stored = new Payment();
        stored.setId(101L);
        stored.setOrderId(11L);
        stored.setUserId(1L);
        stored.setAmount(req.getAmount());
        stored.setPaymentMethod(req.getPaymentMethod());
        stored.setTransactionReference("TXN-TEST-002");
        stored.setPaymentStatus(PaymentStatus.INITIATED);

        when(paymentRepository.findByOrderId(11L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            if (p.getId() == null) p.setId(101L);
            return p;
        });
        when(paymentRepository.findById(101L)).thenReturn(Optional.of(stored));

        PaymentResponse res = paymentService.processPayment(req);

        assertEquals(PaymentStatus.FAILED, res.getPaymentStatus());
        assertNotNull(res.getFailureReason());
    }

    @Test
    void duplicatePaymentForSameOrderIsPrevented() {
        Payment existing = new Payment();
        existing.setId(1L);
        existing.setOrderId(10L);
        existing.setPaymentStatus(PaymentStatus.SUCCESS);
        existing.setTransactionReference("TXN-EXISTING");

        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.of(existing));

        PaymentRequest req = buildRequest(10L, 1L, new BigDecimal("1000.00"), PaymentMethod.UPI_SIMULATED, false);
        assertThrows(DuplicatePaymentException.class, () -> paymentService.initiatePayment(req));
    }

    @Test
    void getPaymentByOrderIdThrowsWhenNotFound() {
        when(paymentRepository.findByOrderId(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> paymentService.getPaymentByOrderId(999L));
    }

    private PaymentRequest buildRequest(Long orderId, Long userId, BigDecimal amount,
                                          PaymentMethod method, boolean simulateFailure) {
        PaymentRequest req = new PaymentRequest();
        req.setOrderId(orderId);
        req.setUserId(userId);
        req.setAmount(amount);
        req.setPaymentMethod(method);
        req.setSimulateFailure(simulateFailure);
        return req;
    }
}
