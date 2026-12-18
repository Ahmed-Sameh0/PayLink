package com.paylink.payment.application.payment;

import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.TopUpNetCallbackRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.payment.domain.Payment;
import java.util.Objects;
import java.util.Optional;

public class ReceiveTopUpNetCallback {

    private final PaymentRepository paymentRepository;
    private final TopUpNetCallbackRepository callbackRepository;
    private final WalletPort walletPort;
    private final RefundFailedPayment refundFailedPayment;

    public ReceiveTopUpNetCallback(
            PaymentRepository paymentRepository,
            TopUpNetCallbackRepository callbackRepository,
            WalletPort walletPort,
            RefundFailedPayment refundFailedPayment) {

        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.callbackRepository = Objects.requireNonNull(callbackRepository);
        this.walletPort = Objects.requireNonNull(walletPort);
        this.refundFailedPayment = Objects.requireNonNull(refundFailedPayment);
    }

    public void execute(
            String eventId,
            String paymentReference,
            TopUpNetCallbackResult result) {

        // 1. Validate callback data
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Event ID cannot be empty");
        }
        if (paymentReference == null || paymentReference.isBlank()) {
            throw new IllegalArgumentException("Payment reference cannot be empty");
        }
        Objects.requireNonNull(result, "Callback result cannot be null");

        // 2. Check duplicate callback
        if (callbackRepository.existsByEventId(eventId)) {
            return;
        }

        // 3. Find payment
        Optional<Payment> existing = paymentRepository.findByReference(paymentReference);
        if (existing.isEmpty()) {
            throw new IllegalArgumentException("Payment not found");
        }
        Payment payment = existing.get();

        // 4. Handle payment state
        switch (payment.getStatus()) {
            case SENT_TO_BILLER:
            case UNKNOWN:
                if (result == TopUpNetCallbackResult.SUCCESS) {
                    boolean captured = walletPort.captureFunds(
                            paymentReference,
                            payment.getTotalAmount());
                    if (!captured) {
                        throw new IllegalStateException("Failed to capture wallet funds");
                    }
                    payment.markAsCompleted("TopUpNet confirmed payment success");
                    paymentRepository.save(payment);
                } else {
                    payment.markAsFailed("TopUpNet confirmed payment failure");
                    paymentRepository.save(payment);
                    refundFailedPayment.execute(paymentReference);
                }
                break;

            case FAILED:
                if (result == TopUpNetCallbackResult.FAILED) {
                    refundFailedPayment.execute(paymentReference);
                } else {
                    throw new IllegalStateException(
                            "Conflicting callback result for failed payment");
                }
                break;

            case COMPLETED:
                if (result != TopUpNetCallbackResult.SUCCESS) {
                    throw new IllegalStateException(
                            "Conflicting callback result for completed payment");
                }
                break;

            case REFUNDED:
                if (result != TopUpNetCallbackResult.FAILED) {
                    throw new IllegalStateException(
                            "Conflicting callback result for refunded payment");
                }
                break;

            case INITIATED:
            case FUNDS_HELD:
            case REJECTED:
                throw new IllegalStateException(
                        "Payment is not in a valid state for TopUpNet callback");

            default:
                throw new IllegalStateException("Unsupported payment state");
        }

        // 5. Record callback as processed only after successful handling
        callbackRepository.markAsProcessed(eventId);
    }
}