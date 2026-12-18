package com.paylink.reconciliation.domain;

public enum DifferenceType {
    /** The biller lists a payment PayLink has no record of. */
    MISSING_IN_PAYLINK,
    /** PayLink completed a payment the biller does not list. */
    MISSING_IN_SETTLEMENT,
    /** Same payment, different amount. */
    AMOUNT_MISMATCH,
    /** Same payment, states disagree (for example biller PAID, PayLink FAILED). */
    STATUS_MISMATCH,
    /** The same reference appears more than once in the file. */
    DUPLICATE_IN_SETTLEMENT
}
