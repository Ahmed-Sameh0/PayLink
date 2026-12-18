package com.paylink.fees.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.paylink.fees.application.ports.FeeRuleRepository;
import com.paylink.fees.application.ports.PromotionRepository;
import com.paylink.fees.domain.FeeRuleDefinition;
import com.paylink.fees.domain.FeeStrategyFactory;
import com.paylink.shared.domain.Money;

/** Public interface of the Fees module for Payment Processing: bill amount in, fee out. */
public class CalculateFee {

    private final FeeRuleRepository feeRules;
    private final PromotionRepository promotions;
    private final Clock clock;

    public CalculateFee(FeeRuleRepository feeRules, PromotionRepository promotions, Clock clock) {
        this.feeRules = Objects.requireNonNull(feeRules);
        this.promotions = Objects.requireNonNull(promotions);
        this.clock = Objects.requireNonNull(clock);
    }

    public Money execute(String billerCode, Money billAmount) {
        Objects.requireNonNull(billerCode, "billerCode cannot be null");
        Objects.requireNonNull(billAmount, "billAmount cannot be null");

        FeeRuleDefinition rule = feeRules.findByBillerCode(billerCode)
                .orElseThrow(() -> new FeeRuleNotFoundException(billerCode));

        Instant now = clock.instant();
        boolean promotionActive = promotions.findByBillerCode(billerCode).stream()
                .anyMatch(promotion -> promotion.isActiveFor(billerCode, now));

        if (promotionActive) {
            return new Money(BigDecimal.ZERO.setScale(2), billAmount.getCurrency());
        }
        return FeeStrategyFactory.create(rule).calculate(billAmount);
    }
}
