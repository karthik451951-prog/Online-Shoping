package com.shopsphere.payment.dto;

import java.math.BigDecimal;

public class PaymentSummaryResponse {
    private BigDecimal totalRevenue;
    private long totalPayments;
    private long successfulPayments;
    private long failedPayments;
    private long initiatedPayments;
    private long refundedPayments;

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(BigDecimal totalRevenue) {
        this.totalRevenue = totalRevenue;
    }

    public long getTotalPayments() {
        return totalPayments;
    }

    public void setTotalPayments(long totalPayments) {
        this.totalPayments = totalPayments;
    }

    public long getSuccessfulPayments() {
        return successfulPayments;
    }

    public void setSuccessfulPayments(long successfulPayments) {
        this.successfulPayments = successfulPayments;
    }

    public long getFailedPayments() {
        return failedPayments;
    }

    public void setFailedPayments(long failedPayments) {
        this.failedPayments = failedPayments;
    }

    public long getInitiatedPayments() {
        return initiatedPayments;
    }

    public void setInitiatedPayments(long initiatedPayments) {
        this.initiatedPayments = initiatedPayments;
    }

    public long getRefundedPayments() {
        return refundedPayments;
    }

    public void setRefundedPayments(long refundedPayments) {
        this.refundedPayments = refundedPayments;
    }
}
