package com.paylink.payment.presentation.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentHistory;

public record PaymentResponse(
        String reference,
        String status,
        BigDecimal billAmount,
        BigDecimal feeAmount,
        BigDecimal totalAmount,
        String currency,
        int requeryAttemptCount,
        Instant createdAt,
        List<PaymentHistoryResponse> history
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
                payment.getCreatedAt(),
                payment.getHistories().stream().map(PaymentHistoryResponse::from).toList()
        );
    }

    public record PaymentHistoryResponse(
            String fromStatus, String toStatus, String reason, Instant occurredAt) {

        static PaymentHistoryResponse from(PaymentHistory history) {
            return new PaymentHistoryResponse(
                    history.getFromStatus().name(),
                    history.getToStatus().name(),
                    history.getReason(),
                    history.getOccurredAt());
        }
    }
}