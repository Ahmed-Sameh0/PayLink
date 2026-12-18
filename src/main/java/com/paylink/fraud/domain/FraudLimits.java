package com.paylink.fraud.domain;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.ZoneId;

/** All fraud numbers. They come from configuration, never from code (NFR-MOD-3). */
public record FraudLimits(
        BigDecimal minimumSinglePayment,
        BigDecimal maximumSinglePayment,
        BigDecimal basicDailyLimit,
        BigDecimal verifiedDailyLimit,
        int velocityMaxPayments,
        Duration velocityWindow,
        Duration velocityBlockDuration,
        ZoneId businessZone) {

    public FraudLimits {
        if (minimumSinglePayment.signum() < 0
                || minimumSinglePayment.compareTo(maximumSinglePayment) > 0) {
            throw new IllegalArgumentException("minimum single payment must be between 0 and the maximum");
        }
        if (basicDailyLimit.signum() < 0 || verifiedDailyLimit.compareTo(basicDailyLimit) < 0) {
            throw new IllegalArgumentException("daily limits must be positive and verified >= basic");
        }
        if (velocityMaxPayments < 1) {
            throw new IllegalArgumentException("velocityMaxPayments must be at least 1");
        }
    }

    /** The brief's default values (section 2.6). */
    public static FraudLimits defaults() {
        return new FraudLimits(
                new BigDecimal("5.00"),
                new BigDecimal("10000.00"),
                new BigDecimal("5000.00"),
                new BigDecimal("30000.00"),
                5,
                Duration.ofSeconds(60),
                Duration.ofMinutes(10),
                ZoneId.of("Africa/Cairo"));
    }
}
