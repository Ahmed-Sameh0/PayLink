package com.paylink.reconciliation.domain;

public record ReconciliationDifference(
        DifferenceType type, String paymentReference, String details) {
}
