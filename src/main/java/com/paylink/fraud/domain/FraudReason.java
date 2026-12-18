package com.paylink.fraud.domain;

public enum FraudReason {
    ACCOUNT_BLOCKED,
    BELOW_MINIMUM_AMOUNT,
    ABOVE_SINGLE_PAYMENT_LIMIT,
    DAILY_LIMIT_EXCEEDED
}
