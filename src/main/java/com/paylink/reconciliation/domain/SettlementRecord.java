package com.paylink.reconciliation.domain;

import java.util.Objects;

import com.paylink.shared.domain.Money;

/** One line of a biller's settlement file. */
public record SettlementRecord(String paymentReference, Money amount, SettlementResult result) {

    public SettlementRecord {
        Objects.requireNonNull(paymentReference);
        Objects.requireNonNull(amount);
        Objects.requireNonNull(result);
    }
}
