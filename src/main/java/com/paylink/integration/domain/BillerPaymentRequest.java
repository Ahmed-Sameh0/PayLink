package com.paylink.integration.domain;

import com.paylink.shared.domain.Money;
import java.util.Objects;

/** Normalized payment instruction sent to any biller adapter. */
public record BillerPaymentRequest(
    String billerCode,
    String paymentReference,
    String customerReference,
    Money amount,
    String callbackUrl) {

  /** Validates required payment instruction fields. */
  public BillerPaymentRequest {
    billerCode = requireNonBlank(billerCode, "billerCode");
    paymentReference = requireNonBlank(paymentReference, "paymentReference");
    customerReference = requireNonBlank(customerReference, "customerReference");
    Objects.requireNonNull(amount, "amount must not be null");
  }

  private static String requireNonBlank(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }
}