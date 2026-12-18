package com.paylink.payment.presentation.dto;

import java.math.BigDecimal;
import java.util.Map;

public record PayBillRequest(
        String reference,
        String idempotencyKey,
        String billerCode,
        String serviceType,
        String customerReference,
        BigDecimal billAmount,
        String currency,
        Map<String, String> inputs
) {
}