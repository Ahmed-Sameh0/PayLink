package com.paylink.payment.infrastructure.persistence.entity;

import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentHistory;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.shared.domain.Money;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Entity
@Table(
    name = "payments",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_payments_idempotency_key",
            columnNames = "idempotency_key"
        )
    }
)
public class PaymentEntity {

    @Id
    @Column(nullable = false, length = 100)
    private String reference;

    @Column(name = "idempotency_key", nullable = false, length = 150)
    private String idempotencyKey;

    @Column(name = "customer_id", nullable = false, length = 100)
    private String customerId;

    @Column(name = "biller_code", nullable = false, length = 50)
    private String billerCode;

    @Column(name = "bill_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal billAmount;

    @Column(name = "bill_currency", nullable = false, length = 10)
    private String billCurrency;

    @Column(name = "fee_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal feeAmount;

    @Column(name = "fee_currency", nullable = false, length = 10)
    private String feeCurrency;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalAmount;

    @Column(name = "total_currency", nullable = false, length = 10)
    private String totalCurrency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status;

    @Column(name = "requery_attempt_count", nullable = false)
    private int requeryAttemptCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(
        mappedBy = "payment",
        cascade = CascadeType.ALL,
        orphanRemoval = true
    )
    private List<PaymentHistoryEntity> histories = new ArrayList<>();

    protected PaymentEntity() {
    }

    public static PaymentEntity fromDomain(Payment payment) {
        PaymentEntity entity = new PaymentEntity();
        entity.updateFromDomain(payment);
        return entity;
    }

    public void updateFromDomain(Payment payment) {
        this.reference = payment.getReference();
        this.idempotencyKey = payment.getIdempotencyKey();
        this.customerId = payment.getCustomerId();
        this.billerCode = payment.getBillerCode();

        this.billAmount = payment.getBillAmount().getAmount();
        this.billCurrency = payment.getBillAmount().getCurrency();

        this.feeAmount = payment.getFeeAmount().getAmount();
        this.feeCurrency = payment.getFeeAmount().getCurrency();

        this.totalAmount = payment.getTotalAmount().getAmount();
        this.totalCurrency = payment.getTotalAmount().getCurrency();

        this.status = payment.getStatus();
        this.requeryAttemptCount = payment.getRequeryAttemptCount();
        this.createdAt = payment.getCreatedAt();

        this.histories.clear();
        for (PaymentHistory history : payment.getHistories()) {
            this.histories.add(PaymentHistoryEntity.fromDomain(history, this));
        }
    }

    public Payment toDomain() {
        List<PaymentHistory> domainHistories = histories.stream()
            .map(PaymentHistoryEntity::toDomain)
            .collect(Collectors.toList());

        return Payment.reconstitute(
            reference,
            idempotencyKey,
            customerId,
            billerCode,
            new Money(billAmount, billCurrency),
            new Money(feeAmount, feeCurrency),
            new Money(totalAmount, totalCurrency),
            status,
            requeryAttemptCount,
            createdAt,
            domainHistories
        );
    }
}