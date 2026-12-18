package com.paylink.shared.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyArithmeticTest {

  private static Money egp(String v) {
    return new Money(new BigDecimal(v), "EGP");
  }

  @Test
  void addsAmountsWithExactDecimals() {
    assertEquals(egp("0.30"), egp("0.10").add(egp("0.20")));
  }

  @Test
  void subtractsAmounts() {
    assertEquals(egp("347.50"), egp("352.50").subtract(egp("5.00")));
  }

  @Test
  void subtractingMoreThanHeldIsRejectedBecauseMoneyIsNeverNegative() {
    assertThrows(IllegalArgumentException.class, () -> egp("1").subtract(egp("2")));
  }

  @Test
  void rejectsMixedCurrencies() {
    assertThrows(IllegalArgumentException.class, () -> egp("1").add(new Money(BigDecimal.ONE, "USD")));
  }

  @Test
  void comparesAmounts() {
    assertTrue(egp("5").isLessThan(egp("5.01")));
    assertTrue(egp("5.01").isGreaterThan(egp("5")));
    assertFalse(egp("5.00").isLessThan(egp("5")));
  }

  @Test
  void detectsZeroAndPositive() {
    assertTrue(Money.zero("EGP").isZero());
    assertFalse(Money.zero("EGP").isPositive());
    assertTrue(egp("0.01").isPositive());
  }
}
