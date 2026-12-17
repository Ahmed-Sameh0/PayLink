
package com.paylink.payment.infrastructure.persistence.adapter;

import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.infrastructure.persistence.entity.PaymentEntity;
import com.paylink.payment.infrastructure.persistence.repository.SpringDataPaymentRepository;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
@Transactional
public class PaymentRepositoryAdapter implements PaymentRepository {

    private final SpringDataPaymentRepository repository;

    public PaymentRepositoryAdapter(
            SpringDataPaymentRepository repository) {
        this.repository = repository;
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
}
