package com.paylink.payment.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class RefundRequest {

    private final UUID id;
    private final String reason;
    private RefundRequestStatus status;
    private final Instant requestedAt;
    private Instant decisionAt;
    private final String paymentReference;
    private final String customerId;

    public RefundRequest(String paymentReference, String customerId, String reason) {
        Objects.requireNonNull(paymentReference, "paymentReference cannot be null");
        Objects.requireNonNull(customerId, "customerId cannot be null");
        Objects.requireNonNull(reason, "reason cannot be null");

        if (paymentReference.isBlank() || customerId.isBlank() || reason.isBlank()) {
            throw new IllegalArgumentException("Fields cannot be blank");
        }

        this.id = UUID.randomUUID();
        this.paymentReference = paymentReference;
        this.customerId = customerId;
        this.reason = reason;
        this.status = RefundRequestStatus.SUBMITTED;
        this.requestedAt = Instant.now();
    }

    public void markAsUnderReview() {
        if (this.status != RefundRequestStatus.SUBMITTED) {
            throw new IllegalStateException("Cannot mark refund request as UNDER_REVIEW when status is " + this.status);
        }
        this.status = RefundRequestStatus.UNDER_REVIEW;
    }

    public void approve() {
        if (this.status != RefundRequestStatus.UNDER_REVIEW) {
            throw new IllegalStateException("Cannot approve refund request when status is " + this.status);
        }
        this.status = RefundRequestStatus.APPROVED;
        this.decisionAt = Instant.now();
    }

    public void reject() {
        if (this.status != RefundRequestStatus.SUBMITTED && this.status != RefundRequestStatus.UNDER_REVIEW) {
            throw new IllegalStateException("Cannot reject refund request when status is " + this.status);
        }
        this.status = RefundRequestStatus.REJECTED;
        this.decisionAt = Instant.now();
    }

    public UUID getId() {
        return this.id;
    }

    public String getPaymentReference() {
        return this.paymentReference;
    }

    public String getCustomerId() {
        return this.customerId;
    }

    public String getReason() {
        return this.reason;
    }

    public RefundRequestStatus getStatus() {
        return this.status;
    }

    public Instant getRequestedAt() {
        return this.requestedAt;
    }

    public Instant getDecisionAt() {
        return this.decisionAt;
    }


    private RefundRequest(
        UUID id,
        String paymentReference,
        String customerId,
        String reason,
        RefundRequestStatus status,
        Instant requestedAt,
        Instant decisionAt) {

    this.id = Objects.requireNonNull(id);
    this.paymentReference = Objects.requireNonNull(paymentReference);
    this.customerId = Objects.requireNonNull(customerId);
    this.reason = Objects.requireNonNull(reason);
    this.status = Objects.requireNonNull(status);
    this.requestedAt = Objects.requireNonNull(requestedAt);
    this.decisionAt = decisionAt;
}

public static RefundRequest reconstitute(
        UUID id,
        String paymentReference,
        String customerId,
        String reason,
        RefundRequestStatus status,
        Instant requestedAt,
        Instant decisionAt) {

    return new RefundRequest(
            id,
            paymentReference,
            customerId,
            reason,
            status,
            requestedAt,
            decisionAt);
}
}
