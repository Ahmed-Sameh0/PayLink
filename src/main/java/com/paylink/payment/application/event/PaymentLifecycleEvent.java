package com.paylink.payment.application.event;

import com.paylink.payment.domain.Payment;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** In-process lifecycle event emitted when a payment reaches a notifiable state. */
public record PaymentLifecycleEvent(
    Type type,
    String paymentReference,
    String customerId,
    String billerCode,
    BigDecimal billAmount,
    BigDecimal feeAmount,
    BigDecimal totalAmount,
    String reason,
    Instant occurredAt) {

  /** Payment lifecycle states that trigger customer notifications. */
  public enum Type {
    COMPLETED,
    FAILED,
    PROCESSING,
    REFUNDED
  }

  /** Builds a lifecycle event snapshot from a payment aggregate. */
  public static PaymentLifecycleEvent from(
      Payment payment, Type type, String reason, Instant occurredAt) {
    Objects.requireNonNull(payment, "payment must not be null");
    Objects.requireNonNull(type, "type must not be null");
    Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    return new PaymentLifecycleEvent(
        type,
        payment.getReference(),
        payment.getCustomerId(),
        payment.getBillerCode(),
        payment.getBillAmount().getAmount(),
        payment.getFeeAmount().getAmount(),
        payment.getTotalAmount().getAmount(),
        reason,
        occurredAt);
  }
}
