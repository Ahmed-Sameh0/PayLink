package com.paylink.payment.infrastructure.persistence.adapter;

import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.payment.infrastructure.persistence.entity.PaymentEntity;
import com.paylink.payment.infrastructure.persistence.repository.SpringDataPaymentRepository;
import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class PaymentRepositoryAdapter implements PaymentRepository {

    private static final Set<PaymentStatus> DAILY_LIMIT_STATUSES = Set.of(
            PaymentStatus.FUNDS_HELD,
            PaymentStatus.SENT_TO_BILLER,
            PaymentStatus.COMPLETED,
            PaymentStatus.UNKNOWN
    );

    private final SpringDataPaymentRepository repository;
    private final String defaultCurrency;

    public PaymentRepositoryAdapter(
            SpringDataPaymentRepository repository,
            @Value("${paylink.currency:EGP}") String defaultCurrency) {
        this.repository = repository;
        this.defaultCurrency = defaultCurrency;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findByIdempotencyKey(String idempotencyKey) {
        return repository.findByIdempotencyKey(idempotencyKey)
                .map(PaymentEntity::toDomain);
    }

    @Override
    public void save(Payment payment) {
        PaymentEntity entity = repository.findById(payment.getReference())
                .orElse(null);

        if (entity == null) {
            entity = PaymentEntity.fromDomain(payment);
        } else {
            entity.updateFromDomain(payment);
        }

        repository.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findByReference(String reference) {
        return repository.findById(reference)
                .map(PaymentEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Payment> findByBillerCodeAndCreatedAtBetween(
            String billerCode,
            Instant startInclusive,
            Instant endExclusive) {
        return repository
                .findByBillerCodeAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        billerCode, startInclusive, endExclusive)
                .stream()
                .map(PaymentEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Money totalPaidSince(String customerId, Instant since) {
        BigDecimal total = repository.sumBillAmountByCustomerIdAndCreatedAtSince(
                customerId, since, DAILY_LIMIT_STATUSES);
        return new Money(total == null ? BigDecimal.ZERO : total, defaultCurrency);
    }

    @Override
    @Transactional(readOnly = true)
    public long countStartedSince(String customerId, Instant since) {
        return repository.countByCustomerIdAndCreatedAtGreaterThanEqual(customerId, since);
    }
}