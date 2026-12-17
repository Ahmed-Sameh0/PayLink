
package com.paylink.shared.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class MoneyTest {

    @Test
    void shouldCreateMoneyWhenValidValuesAreProvided() {
        Money money = new Money(
                new BigDecimal("100.50"),
                "EGP"
        );

        assertEquals(new BigDecimal("100.50"), money.getAmount());
        assertEquals("EGP", money.getCurrency());
    }

    @Test
    void shouldAllowZeroAmount() {
        Money money = new Money(
                BigDecimal.ZERO,
                "EGP"
        );

        assertEquals(BigDecimal.ZERO, money.getAmount());
    }

    @Test
    void shouldThrowExceptionWhenAmountIsNull() {
        assertThrows(NullPointerException.class, () ->
                new Money(null, "EGP")
        );
    }

    @Test
    void shouldThrowExceptionWhenCurrencyIsNull() {
        assertThrows(NullPointerException.class, () ->
                new Money(BigDecimal.TEN, null)
        );
    }

    @Test
    void shouldThrowExceptionWhenAmountIsNegative() {
        assertThrows(IllegalArgumentException.class, () ->
                new Money(new BigDecimal("-10"), "EGP")
        );
    }

    @Test
    void shouldThrowExceptionWhenCurrencyIsBlank() {
        assertThrows(IllegalArgumentException.class, () ->
                new Money(BigDecimal.TEN, " ")
        );
    }
}
