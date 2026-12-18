package com.paylink.fraud.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.paylink.fraud.application.CheckFraud;
import com.paylink.fraud.application.ports.AccountBlockPort;
import com.paylink.fraud.application.ports.PaymentActivityPort;
import com.paylink.shared.domain.Money;
import com.paylink.shared.domain.VerificationLevel;

class FraudChainTest {

    /** In-memory fake of both ports; payments are (accountId, time, amount). */
    static class FakeWorld implements AccountBlockPort, PaymentActivityPort {
        record Entry(String account, Instant at, BigDecimal amount) {
        }

        final List<Entry> payments = new ArrayList<>();
        final Map<String, Instant> blockedUntil = new HashMap<>();
        final List<String> blockSources = new ArrayList<>();

        @Override
        public boolean isBlocked(String accountId, Instant now) {
            Instant until = blockedUntil.get(accountId);
            return until != null && now.isBefore(until);
        }

        @Override
        public void blockUntil(String accountId, String source, Instant until, String reason) {
            blockedUntil.put(accountId, until);
            blockSources.add(source);
        }

        @Override
        public Money totalPaidSince(String accountId, Instant since) {
            BigDecimal sum = payments.stream()
                    .filter(p -> p.account().equals(accountId) && !p.at().isBefore(since))
                    .map(Entry::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
            return new Money(sum, "EGP");
        }

        @Override
        public long countStartedSince(String accountId, Instant since) {
            return payments.stream()
                    .filter(p -> p.account().equals(accountId) && !p.at().isBefore(since)).count();
        }

        void pay(String account, Instant at, String amount) {
            payments.add(new Entry(account, at, new BigDecimal(amount)));
        }
    }

    // 12:00 in Cairo (UTC+2 in December), so "today" starts at 22:00 UTC the day before.
    private final Instant now = Instant.parse("2026-12-18T10:00:00Z");
    private FakeWorld world;
    private CheckFraud fraud;

    private static Money egp(String value) {
        return new Money(new BigDecimal(value), "EGP");
    }

    private FraudDecision check(VerificationLevel level, String amount) {
        return fraud.execute(new FraudCheckRequest("sara", level, egp(amount), now));
    }

    @BeforeEach
    void setUp() {
        world = new FakeWorld();
        fraud = CheckFraud.standard(FraudLimits.defaults(), world, world);
    }

    @Test
    void normalPaymentIsApproved() {
        assertTrue(check(VerificationLevel.BASIC, "352.50").approved());
    }

    // ----- single payment limits (5 .. 10,000, inclusive) -----

    @Test
    void minimumBoundary() {
        assertTrue(check(VerificationLevel.VERIFIED, "5.00").approved());
        FraudDecision below = check(VerificationLevel.VERIFIED, "4.99");
        assertFalse(below.approved());
        assertEquals(FraudReason.BELOW_MINIMUM_AMOUNT, below.reason());
    }

    @Test
    void maximumBoundary() {
        assertTrue(check(VerificationLevel.VERIFIED, "10000.00").approved());
        FraudDecision above = check(VerificationLevel.VERIFIED, "10000.01");
        assertFalse(above.approved());
        assertEquals(FraudReason.ABOVE_SINGLE_PAYMENT_LIMIT, above.reason());
    }

    // ----- daily limit: 5,000 basic, 30,000 verified -----

    @Test
    void basicAccountDailyLimitBoundary() {
        world.pay("sara", now.minusSeconds(3600), "4000.00");
        assertTrue(check(VerificationLevel.BASIC, "1000.00").approved());
        FraudDecision over = check(VerificationLevel.BASIC, "1000.01");
        assertFalse(over.approved());
        assertEquals(FraudReason.DAILY_LIMIT_EXCEEDED, over.reason());
    }

    @Test
    void verifiedAccountHasTheHigherLimit() {
        world.pay("sara", now.minusSeconds(3600), "20000.00");
        assertTrue(check(VerificationLevel.VERIFIED, "10000.00").approved());
        assertFalse(check(VerificationLevel.BASIC, "100.00").approved());
    }

    @Test
    void yesterdaysPaymentsDoNotCountToday() {
        // 21:00 UTC yesterday is 23:00 in Cairo yesterday, before today's midnight.
        world.pay("sara", Instant.parse("2026-12-17T21:00:00Z"), "4900.00");
        assertTrue(check(VerificationLevel.BASIC, "5000.00").approved());
    }

    @Test
    void otherAccountsPaymentsDoNotCount() {
        world.pay("someone-else", now.minusSeconds(60), "4900.00");
        assertTrue(check(VerificationLevel.BASIC, "5000.00").approved());
    }

    // ----- velocity: more than 5 payments in 60 seconds blocks for 10 minutes -----

    @Test
    void sixthPaymentInAMinuteIsRejectedAndBlocksTheAccountForTenMinutes() {
        for (int i = 0; i < 5; i++) {
            world.pay("sara", now.minusSeconds(10 + i), "10.00");
        }
        FraudDecision sixth = check(VerificationLevel.VERIFIED, "10.00");

        assertFalse(sixth.approved());
        assertEquals(FraudReason.ACCOUNT_BLOCKED, sixth.reason());
        assertEquals(List.of("VELOCITY"), world.blockSources);
        assertEquals(now.plusSeconds(600), world.blockedUntil.get("sara"));
    }

    @Test
    void fivePaymentsInAMinuteAreStillAllowed() {
        for (int i = 0; i < 4; i++) {
            world.pay("sara", now.minusSeconds(10 + i), "10.00");
        }
        assertTrue(check(VerificationLevel.VERIFIED, "10.00").approved());
    }

    @Test
    void paymentsOlderThanTheWindowDoNotCount() {
        for (int i = 0; i < 5; i++) {
            world.pay("sara", now.minusSeconds(61 + i), "10.00");
        }
        assertTrue(check(VerificationLevel.VERIFIED, "10.00").approved());
    }

    @Test
    void blockedAccountIsRejectedUntilTheBlockExpires() {
        world.blockUntil("sara", "VELOCITY", now.plusSeconds(600), "test");

        FraudDecision blocked = check(VerificationLevel.VERIFIED, "10.00");
        assertFalse(blocked.approved());
        assertEquals(FraudReason.ACCOUNT_BLOCKED, blocked.reason());

        FraudDecision afterExpiry = fraud.execute(new FraudCheckRequest("sara",
                VerificationLevel.VERIFIED, egp("10.00"), now.plusSeconds(601)));
        assertTrue(afterExpiry.approved());
    }

    @Test
    void blockedCheckRunsFirstSoRejectedPaymentsDoNotReachOtherRules() {
        world.blockUntil("sara", "SUPPORT", Instant.MAX, "manual");
        // amount is also invalid, but the reason must be ACCOUNT_BLOCKED (first rule in the chain)
        assertEquals(FraudReason.ACCOUNT_BLOCKED, check(VerificationLevel.BASIC, "1.00").reason());
    }

    @Test
    void anInvalidAmountDoesNotTriggerTheVelocityBlock() {
        for (int i = 0; i < 5; i++) {
            world.pay("sara", now.minusSeconds(10 + i), "10.00");
        }
        FraudDecision decision = check(VerificationLevel.VERIFIED, "10000.01");
        assertEquals(FraudReason.ABOVE_SINGLE_PAYMENT_LIMIT, decision.reason());
        assertTrue(world.blockedUntil.isEmpty());
    }
}
