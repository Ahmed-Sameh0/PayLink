package com.paylink.payment.application.ports;

import com.paylink.payment.domain.Payment;
import com.paylink.shared.domain.Money;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByReference(String reference);

    void save(Payment payment);

    List<Payment> findByBillerCodeAndCreatedAtBetween(
            String billerCode,
            Instant startInclusive,
            Instant endExclusive
    );

    Money totalPaidSince(String customerId, Instant since);

    long countStartedSince(String customerId, Instant since);
}