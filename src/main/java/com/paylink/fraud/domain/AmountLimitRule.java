package com.paylink.fraud.domain;

import java.math.BigDecimal;

/** Single payment must be between the minimum and maximum, both inclusive. */
public class AmountLimitRule extends FraudRule {

    private final FraudLimits limits;

    public AmountLimitRule(FraudLimits limits) {
        this.limits = limits;
    }

    @Override
    protected FraudDecision evaluate(FraudCheckRequest request) {
        BigDecimal amount = request.amount().getAmount();
        if (amount.compareTo(limits.minimumSinglePayment()) < 0) {
            return FraudDecision.reject(FraudReason.BELOW_MINIMUM_AMOUNT,
                    "Minimum payment is " + limits.minimumSinglePayment() + " EGP");
        }
        if (amount.compareTo(limits.maximumSinglePayment()) > 0) {
            return FraudDecision.reject(FraudReason.ABOVE_SINGLE_PAYMENT_LIMIT,
                    "Maximum single payment is " + limits.maximumSinglePayment() + " EGP");
        }
        return FraudDecision.approve();
    }
}
