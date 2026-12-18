package com.paylink.payment.application.adapters;

import com.paylink.payment.application.payment.RefundFailedPayment;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.reconciliation.application.ports.UnknownPaymentResolverPort;
import java.util.Objects;

public class UnknownPaymentResolverAdapter implements UnknownPaymentResolverPort {

    private final PaymentRepository paymentRepository;
    private final WalletPort walletPort;
    private final RefundFailedPayment refundFailedPayment;

    public UnknownPaymentResolverAdapter(
            PaymentRepository paymentRepository,
            WalletPort walletPort,
            RefundFailedPayment refundFailedPayment) {

        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.walletPort = Objects.requireNonNull(walletPort);
        this.refundFailedPayment = Objects.requireNonNull(refundFailedPayment);
    }

    @Override
    public void confirmCompleted(String paymentReference, String reason) {
        Payment payment = requireUnknown(paymentReference);
        boolean captured = walletPort.captureFunds(paymentReference, payment.getTotalAmount());
        if (!captured) {
            throw new IllegalStateException("Failed to capture wallet funds");
        }
        payment.markAsCompleted(reason);
        paymentRepository.save(payment);
    }

    @Override
    public void markFailed(String paymentReference, String reason) {
        Payment payment = requireUnknown(paymentReference);
        payment.markAsFailed(reason);
        paymentRepository.save(payment);
        refundFailedPayment.execute(paymentReference);
    }

    private Payment requireUnknown(String paymentReference) {
        Payment payment = paymentRepository.findByReference(paymentReference)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        if (payment.getStatus() != PaymentStatus.UNKNOWN) {
            throw new IllegalStateException("Only UNKNOWN payments can be resolved");
        }
        return payment;
    }
}