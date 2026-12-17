package com.paylink.payment.application.ports;

import java.util.UUID;
import com.paylink.shared.domain.Money;

public interface WalletPort {

    boolean releaseFunds(String paymentReference, Money amount);

    boolean creditRefund(
        UUID refundRequestId,
        String paymentReference,
        Money amount
    );
}