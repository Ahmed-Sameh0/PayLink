package com.paylink.fraud.domain;

import java.util.Objects;

public record FraudDecision(boolean approved, FraudReason reason, String message) {

    public static FraudDecision approve() {
        return new FraudDecision(true, null, "OK");
    }

    public static FraudDecision reject(FraudReason reason, String message) {
        return new FraudDecision(false, Objects.requireNonNull(reason), message);
    }
}
