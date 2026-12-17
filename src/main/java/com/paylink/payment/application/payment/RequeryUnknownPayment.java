
package com.paylink.payment.application.payment;

import java.util.Objects;
import java.util.Optional;

import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.BillerGatewayPort;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;

public class RequeryUnknownPayment {

    private static final int MAX_REQUERY_ATTEMPTS = 3;

    private final PaymentRepository paymentRepository;
    private final BillerGatewayPort billerGatewayPort;

    public RequeryUnknownPayment(
            PaymentRepository paymentRepository,
            BillerGatewayPort billerGatewayPort) {

        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.billerGatewayPort = Objects.requireNonNull(billerGatewayPort);
    }

    public Payment execute(String reference) {

        Optional<Payment> existing =
                paymentRepository.findByReference(reference);

        if (existing.isEmpty()) {
            throw new IllegalArgumentException("Payment not found");
        }

        Payment payment = existing.get();

        if (payment.getStatus() != PaymentStatus.UNKNOWN) {
            throw new IllegalStateException(
                    "Only UNKNOWN payments can be requeried");
        }

        if (payment.getRequeryAttemptCount() >= MAX_REQUERY_ATTEMPTS) {
            throw new IllegalStateException(
                    "Maximum requery attempts reached");
        }

        BillerQueryResult result =
                billerGatewayPort.queryPaymentStatus(reference);

        payment.recordRequeryAttempt();

        switch (result) {
            case SUCCESS ->
                    payment.markAsCompleted("Biller confirmed payment success");

            case FAILED ->
                    payment.markAsFailed("Biller confirmed payment failure");

            case UNKNOWN -> {
                // Keep payment status UNKNOWN.
            }
        }

        paymentRepository.save(payment);

        return payment;
    }
}
