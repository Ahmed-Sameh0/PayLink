package com.paylink.payment.presentation.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.paylink.payment.domain.Payment;

public record PaymentResponse(
        String reference,
        String status,
        BigDecimal billAmount,
        BigDecimal feeAmount,
        BigDecimal totalAmount,
        String currency,
        int requeryAttemptCount,
        Instant createdAt
) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getReference(),
                payment.getStatus().name(),
                payment.getBillAmount().getAmount(),
                payment.getFeeAmount().getAmount(),
                payment.getTotalAmount().getAmount(),
                payment.getTotalAmount().getCurrency(),
                payment.getRequeryAttemptCount(),
                payment.getCreatedAt()
        );
    }
}