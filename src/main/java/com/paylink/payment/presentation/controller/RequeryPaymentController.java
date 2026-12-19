package com.paylink.payment.presentation.controller;

import com.paylink.payment.application.payment.RequeryUnknownPayment;
import com.paylink.payment.presentation.dto.PaymentResponse;
import com.paylink.shared.security.AuthenticatedCaller;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.domain.AccountRole;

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
            @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller,
            @PathVariable String reference) {
        if (caller.role() != AccountRole.SUPPORT && caller.role() != AccountRole.ADMIN) {
            throw new NotAuthorizedException("Only support or administrators can requery payments");
        }

        var payment = requeryUnknownPayment.execute(reference);

        return ResponseEntity.ok(PaymentResponse.from(payment));
    }
}