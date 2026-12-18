package com.paylink.fees.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Fee configuration for one biller, as stored in the database or configuration.
 * Only the fields that belong to the chosen type are used.
 */
public record FeeRuleDefinition(
        String billerCode,
        FeeRuleType type,
        BigDecimal fixedAmount,
        BigDecimal percentage,
        BigDecimal minimumFee,
        BigDecimal threshold,
        BigDecimal feeAtOrBelowThreshold,
        BigDecimal feeAboveThreshold) {

    public FeeRuleDefinition {
        Objects.requireNonNull(billerCode, "billerCode cannot be null");
        Objects.requireNonNull(type, "type cannot be null");
    }

    public static FeeRuleDefinition fixed(String billerCode, String fee) {
        return new FeeRuleDefinition(billerCode, FeeRuleType.FIXED, new BigDecimal(fee),
                null, null, null, null, null);
    }

    public static FeeRuleDefinition percentage(String billerCode, String rate, String minimum) {
        return new FeeRuleDefinition(billerCode, FeeRuleType.PERCENTAGE, null,
                new BigDecimal(rate), new BigDecimal(minimum), null, null, null);
    }

    public static FeeRuleDefinition tiered(String billerCode, String threshold,
            String atOrBelow, String above) {
        return new FeeRuleDefinition(billerCode, FeeRuleType.TIERED, null, null, null,
                new BigDecimal(threshold), new BigDecimal(atOrBelow), new BigDecimal(above));
    }
}
