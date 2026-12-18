package com.paylink.fees.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * Zero-fee period for one biller. The start is inclusive and the end is exclusive.
 */
public record Promotion(String billerCode, Instant startsAt, Instant endsAt, boolean enabled) {

    public Promotion {
        Objects.requireNonNull(billerCode, "billerCode cannot be null");
        Objects.requireNonNull(startsAt, "startsAt cannot be null");
        Objects.requireNonNull(endsAt, "endsAt cannot be null");
        if (!endsAt.isAfter(startsAt)) {
            throw new IllegalArgumentException("endsAt must be after startsAt");
        }
    }

    public boolean isActiveFor(String biller, Instant moment) {
        return enabled
                && billerCode.equals(biller)
                && !moment.isBefore(startsAt)
                && moment.isBefore(endsAt);
    }
}
