package com.paylink.fraud.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.paylink.shared.domain.Money;
import com.paylink.shared.domain.VerificationLevel;

/** Shows the Chain of Responsibility itself: order, stopping at the first rejection, extensibility. */
class FraudRuleChainTest {

    private static class RecordingRule extends FraudRule {
        private final String name;
        private final boolean reject;
        private final List<String> calls;

        RecordingRule(String name, boolean reject, List<String> calls) {
            this.name = name;
            this.reject = reject;
            this.calls = calls;
        }

        @Override
        protected FraudDecision evaluate(FraudCheckRequest request) {
            calls.add(name);
            return reject ? FraudDecision.reject(FraudReason.ACCOUNT_BLOCKED, name) : FraudDecision.approve();
        }
    }

    private final FraudCheckRequest request = new FraudCheckRequest("sara", VerificationLevel.BASIC,
            new Money(new BigDecimal("10"), "EGP"), Instant.parse("2026-12-18T10:00:00Z"));

    @Test
    void rulesRunInOrderAndStopAtTheFirstRejection() {
        List<String> calls = new ArrayList<>();
        FraudRule first = new RecordingRule("first", false, calls);
        first.linkWith(new RecordingRule("second", true, calls))
                .linkWith(new RecordingRule("third", false, calls));

        FraudDecision decision = first.check(request);

        assertFalse(decision.approved());
        assertEquals("second", decision.message());
        assertEquals(List.of("first", "second"), calls);
    }

    @Test
    void aNewRuleCanBeAddedWithoutChangingTheOthers() {
        List<String> calls = new ArrayList<>();
        FraudRule first = new RecordingRule("first", false, calls);
        first.linkWith(new RecordingRule("brand-new-rule", false, calls));

        assertTrue(first.check(request).approved());
        assertEquals(List.of("first", "brand-new-rule"), calls);
    }
}
