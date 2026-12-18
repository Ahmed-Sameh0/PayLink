package com.paylink.fees.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.paylink.shared.domain.Money;

/** Rounding helper shared by the fee strategies. Money is always BigDecimal, never double. */
final class FeeMath {

    private FeeMath() {
    }

    static BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    static Money money(BigDecimal value, String currency) {
        return new Money(round(value), currency);
    }
}
