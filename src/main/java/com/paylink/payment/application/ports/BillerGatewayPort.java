package com.paylink.payment.application.ports;

import com.paylink.payment.application.payment.BillerQueryResult;
import com.paylink.payment.application.payment.BillInquiry;
import com.paylink.payment.application.payment.BillerSubmissionResult;
import com.paylink.shared.domain.Money;

public interface BillerGatewayPort {

    BillInquiry inquireBill(String billerCode, String customerReference);

    BillerSubmissionResult submitPayment(
            String billerCode,
            String paymentReference,
            String customerReference,
            Money amount);

    BillerQueryResult queryPaymentStatus(String paymentReference);
}