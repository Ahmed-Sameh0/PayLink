package com.paylink.payment.application.payment;

import com.paylink.payment.application.ports.BillerGatewayPort;
import com.paylink.fees.application.CalculateFee;
import com.paylink.shared.domain.Money;
import java.util.Objects;

public class InquireBill {

    private final BillerGatewayPort billerGateway;
    private final CalculateFee calculateFee;

    public InquireBill(BillerGatewayPort billerGateway, CalculateFee calculateFee) {
        this.billerGateway = Objects.requireNonNull(billerGateway);
        this.calculateFee = Objects.requireNonNull(calculateFee);
    }

    public PaymentQuote execute(String billerCode, String customerReference) {
        Money bill = billerGateway.inquireBill(billerCode, customerReference).amountDue();
        Money fee = calculateFee.execute(billerCode, bill);
        return new PaymentQuote(bill, fee, bill.add(fee));
    }
}
