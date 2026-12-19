package com.paylink.integration.domain;

import com.paylink.shared.domain.Money;
import java.util.Objects;

/** Normalized result of asking a biller how much a customer owes. */
public record BillInquiryResult(
    String billerCode,
    String customerReference,
    Money amountDue,
    boolean found,
    String errorCode,
    String message) {

  /** Validates bill inquiry result fields. */
  public BillInquiryResult {
    billerCode = requireNonBlank(billerCode, "billerCode");
    customerReference = requireNonBlank(customerReference, "customerReference");
    if (found) {
      Objects.requireNonNull(amountDue, "amountDue must not be null when bill is found");
    }
  }

  /** Creates a successful inquiry result. */
  public static BillInquiryResult found(
      String billerCode, String customerReference, Money amountDue) {
    return new BillInquiryResult(billerCode, customerReference, amountDue, true, null, "OK");
  }

  /** Creates a not-found or failed inquiry result. */
  public static BillInquiryResult notFound(
      String billerCode, String customerReference, String errorCode, String message) {
    return new BillInquiryResult(billerCode, customerReference, null, false, errorCode, message);
  }

  private static String requireNonBlank(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }
}