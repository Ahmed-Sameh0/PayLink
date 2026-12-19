package com.paylink.payment.application.adapters;

import com.paylink.fraud.application.ports.PaymentActivityPort;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.shared.domain.Money;
import java.time.Instant;
import java.util.Objects;

public class PaymentActivityAdapter implements PaymentActivityPort {

    private final PaymentRepository paymentRepository;

    public PaymentActivityAdapter(PaymentRepository paymentRepository) {
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
    }

    @Override
    public Money totalPaidSince(String accountId, Instant since) {
        return paymentRepository.totalPaidSince(accountId, since);
    }

    @Override
    public long countStartedSince(String accountId, Instant since) {
        return paymentRepository.countStartedSince(accountId, since);
    }
}