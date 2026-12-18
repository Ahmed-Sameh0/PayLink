package com.paylink.reconciliation.application.ports;

/**
 * Implemented by Payment Processing (Person B). Only for payments in UNKNOWN, as the
 * state table allows: Unknown -> Completed when the biller confirms, Unknown -> Failed
 * when the biller has no such payment. Reconciliation never touches wallets directly.
 */
public interface UnknownPaymentResolverPort {

    void confirmCompleted(String paymentReference, String reason);

    void markFailed(String paymentReference, String reason);
}
