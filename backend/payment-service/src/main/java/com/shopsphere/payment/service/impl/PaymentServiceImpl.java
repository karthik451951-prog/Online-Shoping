package com.shopsphere.payment.service.impl;

import com.shopsphere.payment.dto.PaymentRequest;
import com.shopsphere.payment.dto.PaymentResponse;
import com.shopsphere.payment.dto.PaymentSummaryResponse;
import com.shopsphere.payment.entity.Payment;
import com.shopsphere.payment.entity.PaymentMethod;
import com.shopsphere.payment.entity.PaymentStatus;
import com.shopsphere.payment.exception.BadRequestException;
import com.shopsphere.payment.exception.DuplicatePaymentException;
import com.shopsphere.payment.exception.ResourceNotFoundException;
import com.shopsphere.payment.repository.PaymentRepository;
import com.shopsphere.payment.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentServiceImpl implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentServiceImpl.class);

    private final PaymentRepository paymentRepository;
    private final String simulatorMode;
    private final BigDecimal failAmountThreshold;

    public PaymentServiceImpl(
            PaymentRepository paymentRepository,
            @Value("${payment.simulator.mode:DETERMINISTIC}") String simulatorMode,
            @Value("${payment.simulator.fail-amount-threshold:500000}") BigDecimal failAmountThreshold
    ) {
        this.paymentRepository = paymentRepository;
        this.simulatorMode = simulatorMode;
        this.failAmountThreshold = failAmountThreshold;
    }

    @Override
    @Transactional
    public PaymentResponse initiatePayment(PaymentRequest request) {
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Payment amount must be greater than zero.");
        }

        // Prevent duplicate processing for the same order
        paymentRepository.findByOrderId(request.getOrderId()).ifPresent(existing -> {
            throw new DuplicatePaymentException(
                    "Payment already exists for orderId=" + request.getOrderId()
                            + " (status=" + existing.getPaymentStatus()
                            + ", ref=" + existing.getTransactionReference() + ")");
        });

        Payment payment = new Payment();
        payment.setOrderId(request.getOrderId());
        payment.setUserId(request.getUserId());
        payment.setAmount(request.getAmount());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setTransactionReference(generateTransactionReference());
        payment.setPaymentStatus(PaymentStatus.INITIATED);

        Payment saved = paymentRepository.save(payment);
        log.info("Initiated payment id={} orderId={} ref={} method={}",
                saved.getId(), saved.getOrderId(), saved.getTransactionReference(), saved.getPaymentMethod());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public PaymentResponse processPayment(PaymentRequest request) {
        PaymentResponse initiated = initiatePayment(request);
        Payment payment = findByIdOrThrow(initiated.getId());

        boolean shouldFail = determineFailure(request);
        if (shouldFail) {
            payment.setPaymentStatus(PaymentStatus.FAILED);
            payment.setFailureReason(buildFailureReason(request));
            log.warn("Simulated payment FAILED for orderId={} ref={} reason={}",
                    payment.getOrderId(), payment.getTransactionReference(), payment.getFailureReason());
        } else {
            payment.setPaymentStatus(PaymentStatus.SUCCESS);
            payment.setFailureReason(null);
            log.info("Simulated payment SUCCESS for orderId={} ref={}",
                    payment.getOrderId(), payment.getTransactionReference());
        }

        return mapToResponse(paymentRepository.save(payment));
    }

    @Override
    @Transactional
    public PaymentResponse simulateOutcome(Long paymentId, PaymentStatus outcome) {
        if (outcome != PaymentStatus.SUCCESS && outcome != PaymentStatus.FAILED) {
            throw new BadRequestException("Simulated outcome must be SUCCESS or FAILED.");
        }
        Payment payment = findByIdOrThrow(paymentId);
        if (payment.getPaymentStatus() != PaymentStatus.INITIATED) {
            throw new DuplicatePaymentException(
                    "Payment id=" + paymentId + " is already finalized with status " + payment.getPaymentStatus());
        }
        payment.setPaymentStatus(outcome);
        payment.setFailureReason(outcome == PaymentStatus.FAILED ? "Manually simulated failure." : null);
        return mapToResponse(paymentRepository.save(payment));
    }

    @Override
    @Transactional
    public PaymentResponse refundPayment(Long paymentId) {
        Payment payment = findByIdOrThrow(paymentId);
        if (payment.getPaymentStatus() == PaymentStatus.REFUNDED) {
            throw new DuplicatePaymentException("Payment id=" + paymentId + " has already been refunded.");
        }
        if (payment.getPaymentStatus() != PaymentStatus.SUCCESS) {
            throw new BadRequestException("Only SUCCESS payments can be refunded. Current status: " + payment.getPaymentStatus());
        }
        payment.setPaymentStatus(PaymentStatus.REFUNDED);
        log.info("Refunded payment id={} orderId={} ref={}",
                payment.getId(), payment.getOrderId(), payment.getTransactionReference());
        return mapToResponse(paymentRepository.save(payment));
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Long id) {
        return mapToResponse(findByIdOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrderId(Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for orderId: " + orderId));
        return mapToResponse(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByUserId(Long userId) {
        return paymentRepository.findByUserIdOrderByPaymentDateDesc(userId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAllByOrderByPaymentDateDesc().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentSummaryResponse getPaymentSummary() {
        PaymentSummaryResponse summary = new PaymentSummaryResponse();
        summary.setTotalRevenue(paymentRepository.sumAmountByStatus(PaymentStatus.SUCCESS));
        summary.setTotalPayments(paymentRepository.count());
        summary.setSuccessfulPayments(paymentRepository.countByPaymentStatus(PaymentStatus.SUCCESS));
        summary.setFailedPayments(paymentRepository.countByPaymentStatus(PaymentStatus.FAILED));
        summary.setInitiatedPayments(paymentRepository.countByPaymentStatus(PaymentStatus.INITIATED));
        summary.setRefundedPayments(paymentRepository.countByPaymentStatus(PaymentStatus.REFUNDED));
        return summary;
    }

    /**
     * Deterministic payment simulator for learning and automated testing.
     * COD succeeds immediately (payment recorded upon order confirmation).
     */
    private boolean determineFailure(PaymentRequest request) {
        if ("ALWAYS_FAIL".equalsIgnoreCase(simulatorMode)) {
            return true;
        }
        if ("ALWAYS_SUCCESS".equalsIgnoreCase(simulatorMode)) {
            return false;
        }
        if (Boolean.TRUE.equals(request.getSimulateFailure())) {
            return true;
        }
        if (request.getPaymentMethod() == PaymentMethod.COD) {
            return false;
        }
        return request.getAmount().compareTo(failAmountThreshold) >= 0;
    }

    private String buildFailureReason(PaymentRequest request) {
        if (Boolean.TRUE.equals(request.getSimulateFailure())) {
            return "Simulated payment declined by test flag.";
        }
        if ("ALWAYS_FAIL".equalsIgnoreCase(simulatorMode)) {
            return "Simulator configured in ALWAYS_FAIL mode.";
        }
        return "Simulated amount limit exceeded (threshold: " + failAmountThreshold + ").";
    }

    private String generateTransactionReference() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String randomPart = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        return "TXN-" + datePart + "-" + randomPart;
    }

    private Payment findByIdOrThrow(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + id));
    }

    private PaymentResponse mapToResponse(Payment payment) {
        PaymentResponse res = new PaymentResponse();
        res.setId(payment.getId());
        res.setOrderId(payment.getOrderId());
        res.setUserId(payment.getUserId());
        res.setAmount(payment.getAmount());
        res.setPaymentMethod(payment.getPaymentMethod());
        res.setTransactionReference(payment.getTransactionReference());
        res.setPaymentStatus(payment.getPaymentStatus());
        res.setFailureReason(payment.getFailureReason());
        res.setPaymentDate(payment.getPaymentDate());
        res.setUpdatedAt(payment.getUpdatedAt());
        return res;
    }
}
