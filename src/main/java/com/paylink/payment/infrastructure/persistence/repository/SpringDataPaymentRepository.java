package com.paylink.payment.infrastructure.persistence.repository;

import com.paylink.payment.infrastructure.persistence.entity.PaymentEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataPaymentRepository
        extends JpaRepository<PaymentEntity, String> {

    Optional<PaymentEntity> findByIdempotencyKey(String idempotencyKey);
}