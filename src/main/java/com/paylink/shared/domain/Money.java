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
}
