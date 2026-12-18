package com.paylink.reconciliation.application.ports;

import java.time.LocalDate;
import java.util.List;

import com.paylink.payment.domain.PaymentStatus;
import com.paylink.shared.domain.Money;

/** Implemented by Payment Processing (Person B): read-only view of payments for reconciliation. */
public interface PaymentLookupPort {

    record PaymentSnapshot(String reference, Money billAmount, PaymentStatus status) {
    }

    /** Payments sent to the biller on that business date. */
    List<PaymentSnapshot> findByBillerAndDate(String billerCode, LocalDate date);
}
