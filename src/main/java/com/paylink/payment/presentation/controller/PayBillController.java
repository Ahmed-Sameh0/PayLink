package com.paylink.payment.presentation.controller;

import com.paylink.payment.application.payment.PayBill;
import com.paylink.payment.application.payment.InquireBill;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.presentation.dto.PayBillRequest;
import com.paylink.payment.presentation.dto.PaymentResponse;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.shared.domain.Money;
import com.paylink.shared.security.AuthenticatedCaller;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PayBillController {

    private final PayBill payBill;
    private final InquireBill inquireBill;
    private final PaymentRepository paymentRepository;

    public PayBillController(
            PayBill payBill, InquireBill inquireBill, PaymentRepository paymentRepository) {
        this.payBill = Objects.requireNonNull(payBill);
        this.inquireBill = Objects.requireNonNull(inquireBill);
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> payBill(
            @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller,
            @RequestBody PayBillRequest request) {
        Money billAmount = new Money(request.billAmount(), request.currency());

        var payment = payBill.execute(
                request.reference(),
                request.idempotencyKey(),
                caller.accountId().toString(),
                request.billerCode(),
                request.serviceType(),
                request.customerReference(),
                billAmount,
                request.inputs() == null ? Map.of() : request.inputs()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(PaymentResponse.from(payment));
    }

    @GetMapping("/{reference}")
    public ResponseEntity<PaymentResponse> getPayment(
            @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller,
            @PathVariable String reference) {
        return paymentRepository.findByReference(reference)
                .map(payment -> {
                    if (!caller.isStaff()
                            && !caller.accountId().toString().equals(payment.getCustomerId())) {
                        throw new NotAuthorizedException("You can only view your own payments");
                    }
                    return ResponseEntity.ok(PaymentResponse.from(payment));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/inquiry")
    public ResponseEntity<PaymentInquiryResponse> inquire(
            @RequestBody PaymentInquiryRequest request) {
        var quote = inquireBill.execute(request.billerCode(), request.customerReference());
        Money bill = quote.billAmount();
        Money fee = quote.feeAmount();
        return ResponseEntity.ok(new PaymentInquiryResponse(
                bill.getAmount(), fee.getAmount(), quote.totalAmount().getAmount(),
                bill.getCurrency()));
    }

    public record PaymentInquiryRequest(String billerCode, String customerReference) {}

    public record PaymentInquiryResponse(
            java.math.BigDecimal billAmount,
            java.math.BigDecimal feeAmount,
            java.math.BigDecimal totalAmount,
            String currency) {}
}