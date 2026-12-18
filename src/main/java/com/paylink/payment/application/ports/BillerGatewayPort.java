package com.paylink.payment.application.ports;

import com.paylink.payment.application.payment.BillerQueryResult;
import com.paylink.shared.domain.Money;

public interface BillerGatewayPort {

    BillerQueryResult submitPayment(
            String billerCode,
            String paymentReference,
            String customerReference,
            Money amount
    );

    BillerQueryResult queryPaymentStatus(String paymentReference);
}