
package com.paylink.payment.application.payment;
import com.paylink.shared.domain.Money;
import java.util.Objects;

import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;

public class PayBill {

    private final InitiatePayment initiatePayment;

    public PayBill(InitiatePayment initiatePayment) {
        this.initiatePayment =
                Objects.requireNonNull(initiatePayment);
    }

    public Payment execute(
            String reference,
            String idempotencyKey,
            Money billAmount,
            Money feeAmount,
            Money totalAmount) {

        // 1. Initiate payment and handle idempotency
        Payment payment = initiatePayment.execute(
                reference,
                idempotencyKey,
                billAmount,
                feeAmount,
                totalAmount
        );

        // 2. If this is an existing payment, don't process it again.
        if (payment.getStatus() != PaymentStatus.INITIATED) {
            return payment;
        }

        // 3. Integration points to be completed later:
        // - Calculate fee
        // - Check fraud rules
        // - Hold wallet funds
        // - Send payment to biller
        // - Handle biller response

        return payment;
    }
}
