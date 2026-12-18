package com.paylink.fees.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import com.paylink.shared.domain.Money;

/** Agent commission: a configurable share (default 40%) of the service fee. */
public class CalculateCommission {

    private final BigDecimal commissionRate;

    /** @param commissionRate fraction of the fee, for example 0.40 */
    public CalculateCommission(BigDecimal commissionRate) {
        Objects.requireNonNull(commissionRate, "commissionRate cannot be null");
        if (commissionRate.signum() < 0 || commissionRate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("commissionRate must be between 0 and 1");
        }
        this.commissionRate = commissionRate;
    }

    public Money execute(Money serviceFee) {
        BigDecimal commission = serviceFee.getAmount()
                .multiply(commissionRate)
                .setScale(2, RoundingMode.HALF_UP);
        return new Money(commission, serviceFee.getCurrency());
    }
}
