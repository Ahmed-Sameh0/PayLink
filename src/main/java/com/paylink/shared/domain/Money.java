package com.paylink.shared.domain;

import java.math.BigDecimal;
import java.util.Objects;

public class Money {

    private final  BigDecimal amount;
    private final String currency;


    public Money(BigDecimal amount, String currency) {
        if(amount==null)
        {
            throw new NullPointerException("you must enter amount value");

        }
        if(currency==null)
        {
            throw new NullPointerException("you must enter currency value");
        }
        if(amount.compareTo(BigDecimal.ZERO)<0)
        {
            throw new IllegalArgumentException("amount can not be less than  0  ");
        }
        if(currency.isBlank())
        {
            throw new IllegalArgumentException("currency can not be empty");
        }
        
        
        this.amount = amount;
        this.currency = currency;
    }
         @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Money money = (Money) o;
        return amount.compareTo(money.amount) == 0
                && Objects.equals(currency, money.currency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(amount.stripTrailingZeros(), currency);
    }
    public BigDecimal getAmount() {
        return this.amount;
    }
    public String getCurrency() {
        return this.currency;
    }

    public static Money zero(String currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(this.amount.add(other.amount), currency);
    }

    /** Subtracting more than this amount throws, because Money is never negative. */
    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(this.amount.subtract(other.amount), currency);
    }

    public boolean isLessThan(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount) < 0;
    }

    public boolean isGreaterThan(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount) > 0;
    }

    public boolean isZero() {
        return amount.signum() == 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    private void requireSameCurrency(Money other) {
        Objects.requireNonNull(other, "other money cannot be null");
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("Currency mismatch: " + currency + " vs " + other.currency);
        }
    }
}
