
package com.paylink.payment.application.ports;

import com.paylink.payment.application.payment.BillerQueryResult;

public interface BillerGatewayPort {

    BillerQueryResult queryPaymentStatus(String paymentReference);
}
