package com.paylink.payment.application.ports;

import com.paylink.shared.domain.Money;
import java.util.UUID;

public interface WalletPort {

    boolean holdFunds(UUID customerId, String paymentReference, Money amount);

    boolean captureFunds(String paymentReference, Money amount);

    boolean releaseFunds(String paymentReference, Money amount);

    boolean creditRefund(
            UUID refundRequestId,
            String paymentReference,
            Money amount
    );
}