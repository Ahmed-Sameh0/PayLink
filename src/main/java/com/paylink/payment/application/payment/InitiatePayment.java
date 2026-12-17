
package com.paylink.payment.application.payment;

import java.util.Objects;
import java.util.Optional;

import com.paylink.payment.application.exception.IdempotencyConflictException;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.domain.Payment;
import com.paylink.shared.domain.Money;

public class InitiatePayment {

    private final PaymentRepository paymentRepository;

    public InitiatePayment(PaymentRepository paymentRepository) {
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
    }

    public Payment execute(
            String reference,
            String idempotencyKey,
            Money billAmount,
            Money feeAmount,
            Money totalAmount) {

        Optional<Payment> existing =
                paymentRepository.findByIdempotencyKey(idempotencyKey);

        if (existing.isPresent()) {
            Payment payment = existing.get();

            if (!isSameRequest(
                    payment,
                    reference,
                    billAmount,
                    feeAmount)) {

                throw new IdempotencyConflictException(
                        "Same key used with different payment data");
            }

            return payment;
        }

        Payment payment = new Payment(
                reference,
                idempotencyKey,
                billAmount,
                feeAmount,
                totalAmount
        );

        paymentRepository.save(payment);

        return payment;
    }

    private boolean isSameRequest(
            Payment payment,
            String reference,
            Money billAmount,
            Money feeAmount) {

        return payment.getReference().equals(reference)
                && payment.getBillAmount().equals(billAmount)
                && payment.getFeeAmount().equals(feeAmount);
    }
}
