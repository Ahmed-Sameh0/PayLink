package com.paylink.fees.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.paylink.shared.domain.Money;

class FeeStrategyTest {

    private static Money egp(String value) {
        return new Money(new BigDecimal(value), "EGP");
    }

    @Test
    void fixedFeeIsTheSameForAnyAmount() {
        FeeStrategy fee = new FixedFee(new BigDecimal("2.50"));
        assertEquals(egp("2.50"), fee.calculate(egp("5")));
        assertEquals(egp("2.50"), fee.calculate(egp("350.00")));
        assertEquals(egp("2.50"), fee.calculate(egp("10000")));
    }

    @Test
    void percentageFeeOf100Is1Point50() {
        FeeStrategy fee = new PercentageFee(new BigDecimal("0.015"), new BigDecimal("1.00"));
        assertEquals(egp("1.50"), fee.calculate(egp("100.00")));
    }

    @Test
    void percentageFeeUsesMinimumFor50() {
        FeeStrategy fee = new PercentageFee(new BigDecimal("0.015"), new BigDecimal("1.00"));
        assertEquals(egp("1.00"), fee.calculate(egp("50.00")));
    }

    @Test
    void percentageFeeRoundsHalfUp() {
        // 150.30 * 1.5% = 2.2545 -> 2.25 ; 170.10 * 1.5% = 2.5515 -> 2.55 ; 100.10 * 1.5% = 1.5015 -> 1.50
        FeeStrategy fee = new PercentageFee(new BigDecimal("0.015"), new BigDecimal("1.00"));
        assertEquals(egp("2.25"), fee.calculate(egp("150.30")));
        assertEquals(egp("2.55"), fee.calculate(egp("170.10")));
        // exact half: 10.50 * 0.01 = 0.105 -> 0.11 with HALF_UP
        FeeStrategy onePercent = new PercentageFee(new BigDecimal("0.01"), new BigDecimal("0.00"));
        assertEquals(egp("0.11"), onePercent.calculate(egp("10.50")));
    }

    @Test
    void tieredFeeBoundaryIsInclusive() {
        FeeStrategy fee = new TieredFee(new BigDecimal("200"), new BigDecimal("2"), new BigDecimal("4"));
        assertEquals(egp("2.00"), fee.calculate(egp("200.00")));
        assertEquals(egp("4.00"), fee.calculate(egp("200.01")));
        assertEquals(egp("2.00"), fee.calculate(egp("5")));
    }

    @Test
    void negativeValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FixedFee(new BigDecimal("-1")));
        assertThrows(IllegalArgumentException.class,
                () -> new PercentageFee(new BigDecimal("-0.1"), BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,
                () -> new TieredFee(BigDecimal.TEN, new BigDecimal("-1"), BigDecimal.ONE));
    }

    @Test
    void factoryBuildsTheStrategyFromDefinition() {
        FeeStrategy fixed = FeeStrategyFactory.create(FeeRuleDefinition.fixed("ELECTROCO", "2.50"));
        FeeStrategy pct = FeeStrategyFactory.create(FeeRuleDefinition.percentage("TOPUPNET", "0.015", "1.00"));
        FeeStrategy tier = FeeStrategyFactory.create(FeeRuleDefinition.tiered("NETCO", "200", "2", "4"));
        assertEquals(egp("2.50"), fixed.calculate(egp("100")));
        assertEquals(egp("1.50"), pct.calculate(egp("100")));
        assertEquals(egp("4.00"), tier.calculate(egp("300")));
    }

    @Test
    void factoryRejectsAnInvalidConfigurationValue() {
        assertThrows(IllegalArgumentException.class,
                () -> FeeStrategyFactory.create(FeeRuleDefinition.fixed("ELECTROCO", "-2.50")));
    }
}
