package com.paylink.payment.infrastructure.persistence.entity;

import com.paylink.payment.domain.RefundRequest;
import com.paylink.payment.domain.RefundRequestStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refund_requests")
public class RefundRequestEntity {

    @Id
    @Column(nullable = false)
    private UUID id;

    @Column(name = "payment_reference", nullable = false, length = 100)
    private String paymentReference;

    @Column(name = "customer_id", nullable = false, length = 100)
    private String customerId;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RefundRequestStatus status;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "decision_at")
    private Instant decisionAt;

    protected RefundRequestEntity() {}

    public static RefundRequestEntity fromDomain(RefundRequest request) {
        RefundRequestEntity entity = new RefundRequestEntity();
        entity.updateFromDomain(request);
        return entity;
    }

    public void updateFromDomain(RefundRequest request) {
        this.id = request.getId();
        this.paymentReference = request.getPaymentReference();
        this.customerId = request.getCustomerId();
        this.reason = request.getReason();
        this.status = request.getStatus();
        this.requestedAt = request.getRequestedAt();
        this.decisionAt = request.getDecisionAt();
    }

    public RefundRequest toDomain() {
        return RefundRequest.reconstitute(
                id, paymentReference, customerId, reason, status, requestedAt, decisionAt);
    }
}