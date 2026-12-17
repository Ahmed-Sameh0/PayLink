
package com.paylink.payment.application.payment;

import java.util.Objects;
import java.util.Optional;

import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;

public class RefundFailedPayment {

    private final PaymentRepository paymentRepository;
    private final WalletPort walletPort;

    public RefundFailedPayment(
            PaymentRepository paymentRepository,
            WalletPort walletPort) {

        this.paymentRepository =
                Objects.requireNonNull(paymentRepository);

        this.walletPort =
                Objects.requireNonNull(walletPort);
    }

    public Payment execute(String reference) {

        // 1. Find Payment
        Optional<Payment> existing =
                paymentRepository.findByReference(reference);

        if (existing.isEmpty()) {
            throw new IllegalArgumentException(
                    "Payment not found");
        }

        Payment payment = existing.get();

        // 2. Validate Payment Status
        if (payment.getStatus() != PaymentStatus.FAILED) {
            throw new IllegalStateException(
                    "Only failed payments can be refunded");
        }

        // 3. Release Funds
        boolean released = walletPort.releaseFunds(
                reference,
                payment.getTotalAmount()
        );

        if (!released) {
            throw new IllegalStateException(
                    "Failed to release wallet funds");
        }

        // 4. Update Payment Status
        payment.markAsRefunded("Wallet funds successfully released");

        // 5. Save Payment
        paymentRepository.save(payment);

        return payment;
    }
}
