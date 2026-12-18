package com.paylink.fraud.application.ports;

import java.time.Instant;

/** Implemented by Accounts & Wallet (AccountBlock). Support blocks have no end time. */
public interface AccountBlockPort {

    boolean isBlocked(String accountId, Instant now);

    /** source is VELOCITY or SUPPORT; the block ends at the given instant. */
    void blockUntil(String accountId, String source, Instant until, String reason);
}
