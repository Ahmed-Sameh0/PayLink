package com.paylink.payment.application.payment;

import com.paylink.shared.domain.Money;
import java.util.Objects;

public record PaymentQuote(Money billAmount, Money feeAmount, Money totalAmount) {

    public PaymentQuote {
        Objects.requireNonNull(billAmount);
        Objects.requireNonNull(feeAmount);
        Objects.requireNonNull(totalAmount);
    }
}
