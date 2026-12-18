package com.paylink.payment.application.payment;

import com.paylink.shared.domain.Money;
import java.util.Objects;

public record BillInquiry(Money amountDue, String message) {

    public BillInquiry {
        Objects.requireNonNull(amountDue, "amountDue cannot be null");
    }
}
