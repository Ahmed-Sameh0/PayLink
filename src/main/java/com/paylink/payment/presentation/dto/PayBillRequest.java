package com.paylink.payment.presentation.dto;

import java.math.BigDecimal;

public record PayBillRequest(
        String reference,
        String idempotencyKey,
        String customerId,
        String billerCode,
        String customerReference,
        BigDecimal billAmount,
        BigDecimal feeAmount,
        BigDecimal totalAmount,
        String currency
) {
}