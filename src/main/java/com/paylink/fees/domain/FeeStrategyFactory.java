package com.paylink.fees.domain;

/**
 * Factory pattern: builds the right FeeStrategy from stored configuration, so a changed
 * value is used by the next calculation without a redeploy (FR-24). Invalid values
 * (negative, missing) are rejected by the strategy constructors.
 */
public final class FeeStrategyFactory {

    private FeeStrategyFactory() {
    }

    public static FeeStrategy create(FeeRuleDefinition definition) {
        return switch (definition.type()) {
            case FIXED -> new FixedFee(definition.fixedAmount());
            case PERCENTAGE -> new PercentageFee(definition.percentage(), definition.minimumFee());
            case TIERED -> new TieredFee(definition.threshold(),
                    definition.feeAtOrBelowThreshold(), definition.feeAboveThreshold());
        };
    }
}
