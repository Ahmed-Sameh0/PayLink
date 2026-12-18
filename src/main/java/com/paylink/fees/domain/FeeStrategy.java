package com.paylink.fees.domain;

import com.paylink.shared.domain.Money;

/** Strategy pattern: one implementation per way of calculating a service fee. */
public interface FeeStrategy {

    /** Returns the fee for the bill amount, rounded HALF_UP to 2 decimal places. */
    Money calculate(Money billAmount);
}
