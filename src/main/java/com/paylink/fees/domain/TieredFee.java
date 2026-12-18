package com.paylink.fees.domain;

import java.math.BigDecimal;
import java.util.Objects;

import com.paylink.shared.domain.Money;

/** Two tiers (internet: 2 EGP up to and including 200 EGP, 4 EGP above). */
public class TieredFee implements FeeStrategy {

    private final BigDecimal threshold;
    private final BigDecimal feeAtOrBelowThreshold;
    private final BigDecimal feeAboveThreshold;

    public TieredFee(BigDecimal threshold, BigDecimal feeAtOrBelowThreshold,
            BigDecimal feeAboveThreshold) {
        Objects.requireNonNull(threshold, "threshold cannot be null");
        Objects.requireNonNull(feeAtOrBelowThreshold, "feeAtOrBelowThreshold cannot be null");
        Objects.requireNonNull(feeAboveThreshold, "feeAboveThreshold cannot be null");
        if (threshold.signum() < 0 || feeAtOrBelowThreshold.signum() < 0
                || feeAboveThreshold.signum() < 0) {
            throw new IllegalArgumentException("tier values cannot be negative");
        }
        this.threshold = threshold;
        this.feeAtOrBelowThreshold = feeAtOrBelowThreshold;
        this.feeAboveThreshold = feeAboveThreshold;
    }

    @Override
    public Money calculate(Money billAmount) {
        BigDecimal fee = billAmount.getAmount().compareTo(threshold) <= 0
                ? feeAtOrBelowThreshold
                : feeAboveThreshold;
        return FeeMath.money(fee, billAmount.getCurrency());
    }
}
