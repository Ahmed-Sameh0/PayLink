package com.paylink.payment.application.payment;

public record BillerSubmissionResult(Outcome outcome, String reason) {

    public enum Outcome {
        CONFIRMED,
        ACCEPTED,
        REFUSED,
        UNKNOWN
    }

    public BillerSubmissionResult {
        if (outcome == null) {
            throw new IllegalArgumentException("outcome cannot be null");
        }
    }
}
