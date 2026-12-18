package com.paylink.fraud.application.ports;

import java.time.Instant;

import com.paylink.shared.domain.Money;

/** Implemented by Payment Processing: what the account has already paid or started. */
public interface PaymentActivityPort {

    /** Sum of bill amounts of payments that count toward the daily limit since the instant. */
    Money totalPaidSince(String accountId, Instant since);

    /** Number of payments the account started since the instant. */
    long countStartedSince(String accountId, Instant since);
}
