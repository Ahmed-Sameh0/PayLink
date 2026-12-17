
package com.paylink.payment.application.payment;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.RefundRequestRepository;
import com.paylink.payment.application.ports.WalletPort;

import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.payment.domain.RefundRequest;
import com.paylink.payment.domain.RefundRequestStatus;

public class ApproveRefund {

    private final PaymentRepository paymentRepository;
    private final RefundRequestRepository refundRequestRepository;
    private final WalletPort walletPort;

    public ApproveRefund(
            PaymentRepository paymentRepository,
            RefundRequestRepository refundRequestRepository,
            WalletPort walletPort) {

        this.paymentRepository =
                Objects.requireNonNull(paymentRepository);

        this.refundRequestRepository =
                Objects.requireNonNull(refundRequestRepository);

        this.walletPort =
                Objects.requireNonNull(walletPort);
    }

    public RefundRequest execute(UUID refundRequestId) {

        // 1. Find refund request
        Optional<RefundRequest> existingRequest =
                refundRequestRepository.findById(refundRequestId);

        if (existingRequest.isEmpty()) {
            throw new IllegalArgumentException(
                    "Refund request not found");
        }

        RefundRequest refundRequest = existingRequest.get();

        // 2. Validate refund request status
        if (refundRequest.getStatus()
                != RefundRequestStatus.UNDER_REVIEW) {

            throw new IllegalStateException(
                    "Only refund requests under review can be approved");
        }

        // 3. Find related payment
        Optional<Payment> existingPayment =
                paymentRepository.findByReference(
                        refundRequest.getPaymentReference());

        if (existingPayment.isEmpty()) {
            throw new IllegalArgumentException(
                    "Related payment not found");
        }

        Payment payment = existingPayment.get();

        // 4. Validate payment status
        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new IllegalStateException(
                    "Only completed payments can be refunded");
        }

        // 5. Ask Wallet to credit the customer
        boolean refunded = walletPort.creditRefund(
                refundRequest.getId(),
                payment.getReference(),
                payment.getTotalAmount());

        if (!refunded) {
            throw new IllegalStateException(
                    "Wallet failed to process the refund");
        }

        // 6. Approve the refund request
        refundRequest.approve();

        // 7. Save the updated request
        refundRequestRepository.save(refundRequest);

        return refundRequest;
    }
}
