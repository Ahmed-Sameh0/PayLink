package com.paylink.reconciliation.domain;

/** An Unknown payment that the settlement file settled (Unknown -> Completed or Failed). */
public record UnknownResolution(String paymentReference, SettlementResult outcome) {
}
