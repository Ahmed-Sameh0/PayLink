package com.paylink.payment.application.adapters;

import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.reconciliation.application.ports.PaymentLookupPort;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

public class PaymentLookupAdapter implements PaymentLookupPort {

    private final PaymentRepository paymentRepository;

    public PaymentLookupAdapter(PaymentRepository paymentRepository) {
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
    }

    @Override
    public List<PaymentSnapshot> findByBillerAndDate(String billerCode, LocalDate date) {
        Instant start = date.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        return paymentRepository
                .findByBillerCodeAndCreatedAtBetween(billerCode, start, end)
                .stream()
                .map(p -> new PaymentSnapshot(
                        p.getReference(),
                        p.getBillAmount(),
                        p.getStatus()))
                .toList();
    }
}