package com.paylink.fees.domain;

import java.math.BigDecimal;
import java.util.Objects;

import com.paylink.shared.domain.Money;

/** Percentage of the amount with a minimum (mobile top-up: 1.5%, minimum 1 EGP). */
public class PercentageFee implements FeeStrategy {

    private final BigDecimal rate;
    private final BigDecimal minimumFee;

    /** @param rate fraction, for example 0.015 for 1.5% */
    public PercentageFee(BigDecimal rate, BigDecimal minimumFee) {
        Objects.requireNonNull(rate, "rate cannot be null");
        Objects.requireNonNull(minimumFee, "minimumFee cannot be null");
        if (rate.signum() < 0 || minimumFee.signum() < 0) {
            throw new IllegalArgumentException("rate and minimumFee cannot be negative");
        }
        this.rate = rate;
        this.minimumFee = minimumFee;
    }

    @Override
    public Money calculate(Money billAmount) {
        BigDecimal percentage = FeeMath.round(billAmount.getAmount().multiply(rate));
        BigDecimal fee = percentage.max(FeeMath.round(minimumFee));
        return FeeMath.money(fee, billAmount.getCurrency());
    }
}
