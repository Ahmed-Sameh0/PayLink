package com.paylink.fees.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.paylink.shared.domain.Money;

class CalculateCommissionTest {

    private static Money egp(String value) {
        return new Money(new BigDecimal(value), "EGP");
    }

    private final CalculateCommission commission = new CalculateCommission(new BigDecimal("0.40"));

    @Test
    void agentGets40PercentOfTheFee() {
        assertEquals(egp("1.00"), commission.execute(egp("2.50")));
    }

    @Test
    void zeroFeeMeansZeroCommission() {
        assertEquals(egp("0.00"), commission.execute(egp("0.00")));
    }

    @Test
    void commissionIsRoundedHalfUp() {
        // 1.01 * 0.40 = 0.404 -> 0.40 ; 1.25 * 0.40 = 0.50 ; 1.55 * 0.40 = 0.62
        assertEquals(egp("0.40"), commission.execute(egp("1.01")));
        assertEquals(egp("0.62"), commission.execute(egp("1.55")));
    }

    @Test
    void rateMustBeBetweenZeroAndOne() {
        assertThrows(IllegalArgumentException.class, () -> new CalculateCommission(new BigDecimal("1.5")));
        assertThrows(IllegalArgumentException.class, () -> new CalculateCommission(new BigDecimal("-0.1")));
    }
}
