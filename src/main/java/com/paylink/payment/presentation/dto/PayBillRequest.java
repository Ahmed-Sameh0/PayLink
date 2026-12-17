package com.paylink.payment.presentation.dto;

import java.math.BigDecimal;

public record PayBillRequest(
        String reference,
        String idempotencyKey,
        BigDecimal billAmount,
        BigDecimal feeAmount,
        BigDecimal totalAmount,
        String currency
) {
}