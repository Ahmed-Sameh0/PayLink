package com.paylink.payment.application.payment;

import com.paylink.payment.application.ports.BillerGatewayPort;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.shared.domain.Money;
import java.util.Objects;
import java.util.UUID;

public class PayBill {

    private final InitiatePayment initiatePayment;
    private final PaymentRepository paymentRepository;
    private final WalletPort walletPort;
    private final BillerGatewayPort billerGatewayPort;
    private final RefundFailedPayment refundFailedPayment;

    public PayBill(
            InitiatePayment initiatePayment,
            PaymentRepository paymentRepository,
            WalletPort walletPort,
            BillerGatewayPort billerGatewayPort,
            RefundFailedPayment refundFailedPayment) {

        this.initiatePayment = Objects.requireNonNull(initiatePayment);
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.walletPort = Objects.requireNonNull(walletPort);
        this.billerGatewayPort = Objects.requireNonNull(billerGatewayPort);
        this.refundFailedPayment = Objects.requireNonNull(refundFailedPayment);
    }

    public Payment execute(
            String reference,
            String idempotencyKey,
            String customerId,
            String billerCode,
            String customerReference,
            Money billAmount,
            Money feeAmount,
            Money totalAmount) {

        // 1. Initiate payment and handle idempotency
        Payment payment = initiatePayment.execute(
                reference,
                idempotencyKey,
                customerId,
                billerCode,
                billAmount,
                feeAmount,
                totalAmount
        );

        // 2. If this is an existing payment, don't process it again.
        if (payment.getStatus() != PaymentStatus.INITIATED) {
            return payment;
        }

        // 3. Hold wallet funds
        boolean held = walletPort.holdFunds(
                UUID.fromString(customerId),
                reference,
                totalAmount
        );

        if (!held) {
            payment.markAsRejected("Insufficient wallet funds");
            paymentRepository.save(payment);
            return payment;
        }

        payment.markAsFundsHeld("Wallet funds reserved");
        paymentRepository.save(payment);

        // 4. Persist SENT_TO_BILLER before calling the external biller
        payment.markAsSentToBiller("Submitting payment to biller");
        paymentRepository.save(payment);

        // 5. Submit to biller and handle outcome
        BillerQueryResult result = billerGatewayPort.submitPayment(
                billerCode,
                reference,
                customerReference,
                billAmount
        );

        switch (result) {
            case SUCCESS -> {
                boolean captured = walletPort.captureFunds(reference, totalAmount);
                if (!captured) {
                    throw new IllegalStateException("Failed to capture wallet funds");
                }
                payment.markAsCompleted("Biller confirmed payment success");
                paymentRepository.save(payment);
            }
            case FAILED -> {
                payment.markAsFailed("Biller confirmed payment failure");
                paymentRepository.save(payment);
                return refundFailedPayment.execute(reference);
            }
            case UNKNOWN -> {
                payment.markAsUnknown("Biller payment status unknown");
                paymentRepository.save(payment);
            }
        }

        return payment;
    }
}