package com.paylink.fraud.domain;

import java.time.Instant;
import java.util.Objects;

import com.paylink.shared.domain.Money;
import com.paylink.shared.domain.VerificationLevel;

public record FraudCheckRequest(
        String accountId,
        VerificationLevel level,
        Money amount,
        Instant now) {

    public FraudCheckRequest {
        Objects.requireNonNull(accountId, "accountId cannot be null");
        Objects.requireNonNull(level, "level cannot be null");
        Objects.requireNonNull(amount, "amount cannot be null");
        Objects.requireNonNull(now, "now cannot be null");
    }
}
