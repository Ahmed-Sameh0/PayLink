package com.paylink.fees.domain;

import java.math.BigDecimal;
import java.util.Objects;

import com.paylink.shared.domain.Money;

/** Same fee for every amount (electricity and water: 2.50 EGP). */
public class FixedFee implements FeeStrategy {

    private final BigDecimal fee;

    public FixedFee(BigDecimal fee) {
        Objects.requireNonNull(fee, "fee cannot be null");
        if (fee.signum() < 0) {
            throw new IllegalArgumentException("fee cannot be negative");
        }
        this.fee = fee;
    }

    @Override
    public Money calculate(Money billAmount) {
        return FeeMath.money(fee, billAmount.getCurrency());
    }
}
