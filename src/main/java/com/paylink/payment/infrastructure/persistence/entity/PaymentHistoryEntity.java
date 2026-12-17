package com.paylink.payment.infrastructure.persistence.entity;

import com.paylink.payment.domain.PaymentHistory;
import com.paylink.payment.domain.PaymentStatus;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "payment_histories")
public class PaymentHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_reference", nullable = false)
    private PaymentEntity payment;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", nullable = false, length = 30)
    private PaymentStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 30)
    private PaymentStatus toStatus;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected PaymentHistoryEntity() {
    }

    public static PaymentHistoryEntity fromDomain(
            PaymentHistory history,
            PaymentEntity payment) {

        PaymentHistoryEntity entity = new PaymentHistoryEntity();

        entity.payment = payment;
        entity.fromStatus = history.getFromStatus();
        entity.toStatus = history.getToStatus();
        entity.reason = history.getReason();
        entity.occurredAt = history.getOccurredAt();

        return entity;
    }

    public PaymentHistory toDomain() {
        return PaymentHistory.reconstitute(
            fromStatus,
            toStatus,
            reason,
            occurredAt
        );
    }
}