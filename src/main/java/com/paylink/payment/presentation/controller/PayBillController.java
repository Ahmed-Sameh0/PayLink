package com.paylink.payment.presentation.controller;

import com.paylink.payment.application.payment.PayBill;
import com.paylink.payment.presentation.dto.PayBillRequest;
import com.paylink.payment.presentation.dto.PaymentResponse;
import com.paylink.shared.domain.Money;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PayBillController {

    private final PayBill payBill;

    public PayBillController(PayBill payBill) {
        this.payBill = payBill;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> payBill(@RequestBody PayBillRequest request) {
        Money billAmount = new Money(request.billAmount(), request.currency());
        Money feeAmount = new Money(request.feeAmount(), request.currency());
        Money totalAmount = new Money(request.totalAmount(), request.currency());

        var payment = payBill.execute(
                request.reference(),
                request.idempotencyKey(),
                request.customerId(),
                request.billerCode(),
                request.customerReference(),
                billAmount,
                feeAmount,
                totalAmount
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(PaymentResponse.from(payment));
    }
}