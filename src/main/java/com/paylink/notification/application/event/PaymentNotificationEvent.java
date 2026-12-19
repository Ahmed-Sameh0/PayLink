package com.paylink.notification.application.event;

import com.paylink.notification.domain.NotificationEventType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record PaymentNotificationEvent(
        NotificationEventType eventType,
        String paymentReference,
        String customerId,
        String customerPhone,
        String deviceToken,
        String customerEmail,
        String billerName,
        BigDecimal amount,
        BigDecimal fee,
        BigDecimal total,
        String failureReason,
        Instant occurredAt) {

    public PaymentNotificationEvent {
        Objects.requireNonNull(eventType, "eventType must not be null");
        requireNonBlank(paymentReference, "paymentReference");
        requireNonBlank(customerId, "customerId");
        requireNonBlank(billerName, "billerName");
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(fee, "fee must not be null");
        Objects.requireNonNull(total, "total must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }
}