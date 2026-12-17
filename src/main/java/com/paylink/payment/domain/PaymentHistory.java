package com.paylink.payment.domain;

import java.time.Instant;
import java.util.Objects;

public class PaymentHistory {
    private final PaymentStatus fromStatus;
    private final PaymentStatus toStatus;
    private final String reason;
    private final Instant occurredAt;

    public PaymentHistory(PaymentStatus fromStatus, PaymentStatus toStatus, String reason) {
        Objects.requireNonNull(fromStatus, "fromStatus cannot be null");
        Objects.requireNonNull(toStatus, "toStatus cannot be null");
        Objects.requireNonNull(reason, "reason cannot be null");

        if (reason.isBlank()) {
            throw new IllegalArgumentException("reason cannot be blank");
        }

        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.reason = reason;
        this.occurredAt = Instant.now();
    }



    private PaymentHistory(
        PaymentStatus fromStatus,
        PaymentStatus toStatus,
        String reason,
        Instant occurredAt) {

    this.fromStatus = Objects.requireNonNull(fromStatus);
    this.toStatus = Objects.requireNonNull(toStatus);
    this.reason = Objects.requireNonNull(reason);
    this.occurredAt = Objects.requireNonNull(occurredAt);
}

public static PaymentHistory reconstitute(
        PaymentStatus fromStatus,
        PaymentStatus toStatus,
        String reason,
        Instant occurredAt) {

    return new PaymentHistory(fromStatus, toStatus, reason, occurredAt);
}










    public PaymentStatus getFromStatus() {
        return this.fromStatus;
    }


    public PaymentStatus getToStatus() {
        return this.toStatus;
    }


    public String getReason() {
        return this.reason;
    }


    public Instant getOccurredAt() {
        return this.occurredAt;
    }


}
