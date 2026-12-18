package com.paylink.fees.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class PromotionTest {

    private final Instant start = Instant.parse("2026-12-01T00:00:00Z");
    private final Instant end = Instant.parse("2026-12-10T00:00:00Z");
    private final Promotion promotion = new Promotion("ELECTROCO", start, end, true);

    @Test
    void activeInsideThePeriodForTheChosenBiller() {
        assertTrue(promotion.isActiveFor("ELECTROCO", Instant.parse("2026-12-05T12:00:00Z")));
    }

    @Test
    void startIsInclusiveAndEndIsExclusive() {
        assertTrue(promotion.isActiveFor("ELECTROCO", start));
        assertFalse(promotion.isActiveFor("ELECTROCO", end));
    }

    @Test
    void notActiveOutsideThePeriodOrForAnotherBiller() {
        assertFalse(promotion.isActiveFor("ELECTROCO", Instant.parse("2026-11-30T23:59:59Z")));
        assertFalse(promotion.isActiveFor("AQUACO", Instant.parse("2026-12-05T12:00:00Z")));
    }

    @Test
    void disabledPromotionIsNeverActive() {
        Promotion off = new Promotion("ELECTROCO", start, end, false);
        assertFalse(off.isActiveFor("ELECTROCO", Instant.parse("2026-12-05T12:00:00Z")));
    }

    @Test
    void endMustBeAfterStart() {
        assertThrows(IllegalArgumentException.class, () -> new Promotion("ELECTROCO", end, start, true));
    }
}
