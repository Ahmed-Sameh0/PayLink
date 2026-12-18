package com.paylink.fees.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.paylink.fees.application.ports.FeeRuleRepository;
import com.paylink.fees.application.ports.PromotionRepository;
import com.paylink.fees.domain.FeeRuleDefinition;
import com.paylink.fees.domain.Promotion;
import com.paylink.shared.domain.Money;

class CalculateFeeTest {

    private final Map<String, FeeRuleDefinition> rules = new HashMap<>();
    private final Map<String, List<Promotion>> promotions = new HashMap<>();
    private Instant now = Instant.parse("2026-12-05T10:00:00Z");
    private CalculateFee calculateFee;

    private static Money egp(String value) {
        return new Money(new BigDecimal(value), "EGP");
    }

    @BeforeEach
    void setUp() {
        rules.put("ELECTROCO", FeeRuleDefinition.fixed("ELECTROCO", "2.50"));
        rules.put("AQUACO", FeeRuleDefinition.fixed("AQUACO", "2.50"));
        rules.put("TOPUPNET", FeeRuleDefinition.percentage("TOPUPNET", "0.015", "1.00"));
        rules.put("NETCO", FeeRuleDefinition.tiered("NETCO", "200", "2", "4"));

        FeeRuleRepository ruleRepository = code -> Optional.ofNullable(rules.get(code));
        PromotionRepository promotionRepository = code -> promotions.getOrDefault(code, List.of());
        Clock clock = new Clock() {
            @Override
            public java.time.ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return now;
            }
        };
        calculateFee = new CalculateFee(ruleRepository, promotionRepository, clock);
    }

    @Test
    void electricityAndWaterFeeIsFixed() {
        assertEquals(egp("2.50"), calculateFee.execute("ELECTROCO", egp("350.00")));
        assertEquals(egp("2.50"), calculateFee.execute("AQUACO", egp("90.00")));
    }

    @Test
    void mobileTopUpFeeIsPercentageWithMinimum() {
        assertEquals(egp("1.50"), calculateFee.execute("TOPUPNET", egp("100.00")));
        assertEquals(egp("1.00"), calculateFee.execute("TOPUPNET", egp("50.00")));
    }

    @Test
    void internetFeeIsTiered() {
        assertEquals(egp("2.00"), calculateFee.execute("NETCO", egp("200.00")));
        assertEquals(egp("4.00"), calculateFee.execute("NETCO", egp("200.01")));
    }

    @Test
    void feeIsZeroDuringPromotionForTheChosenBillerOnly() {
        promotions.put("ELECTROCO", List.of(new Promotion("ELECTROCO",
                Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-10T00:00:00Z"), true)));

        assertEquals(egp("0.00"), calculateFee.execute("ELECTROCO", egp("350.00")));
        assertEquals(egp("2.50"), calculateFee.execute("AQUACO", egp("350.00")));
    }

    @Test
    void normalFeeAppliesOutsideThePromotionPeriod() {
        promotions.put("ELECTROCO", List.of(new Promotion("ELECTROCO",
                Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-10T00:00:00Z"), true)));
        now = Instant.parse("2026-12-10T00:00:00Z");

        assertEquals(egp("2.50"), calculateFee.execute("ELECTROCO", egp("350.00")));
    }

    @Test
    void changedConfigurationIsUsedByTheNextCalculationWithoutRedeploy() {
        assertEquals(egp("2.50"), calculateFee.execute("ELECTROCO", egp("100")));
        rules.put("ELECTROCO", FeeRuleDefinition.fixed("ELECTROCO", "3.00"));
        assertEquals(egp("3.00"), calculateFee.execute("ELECTROCO", egp("100")));
    }

    @Test
    void unknownBillerHasNoFeeRule() {
        assertThrows(FeeRuleNotFoundException.class, () -> calculateFee.execute("NOPE", egp("100")));
    }
}
