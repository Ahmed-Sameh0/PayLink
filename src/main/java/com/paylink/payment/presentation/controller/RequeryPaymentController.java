package com.paylink.payment.presentation.controller;

import com.paylink.payment.application.payment.RequeryUnknownPayment;
import com.paylink.payment.presentation.dto.PaymentResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class RequeryPaymentController {

    private final RequeryUnknownPayment requeryUnknownPayment;

    public RequeryPaymentController(
            RequeryUnknownPayment requeryUnknownPayment) {
        this.requeryUnknownPayment = requeryUnknownPayment;
    }

    @PostMapping("/{reference}/requery")
    public ResponseEntity<PaymentResponse> requery(
            @PathVariable String reference) {

        var payment = requeryUnknownPayment.execute(reference);

        return ResponseEntity.ok(PaymentResponse.from(payment));
    }
}