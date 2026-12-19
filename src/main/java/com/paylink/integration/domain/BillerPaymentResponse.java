package com.paylink.integration.domain;

import java.util.Objects;

/** Normalized payment response returned by any biller adapter. */
public record BillerPaymentResponse(
    BillerPaymentOutcome outcome,
    String billerTransactionId,
    String errorCode,
    String message) {

  /** Validates the payment response outcome. */
  public BillerPaymentResponse {
    Objects.requireNonNull(outcome, "outcome must not be null");
  }

  /** Creates a confirmed synchronous payment response. */
  public static BillerPaymentResponse confirmed(String billerTransactionId) {
    return new BillerPaymentResponse(
        BillerPaymentOutcome.CONFIRMED, billerTransactionId, null, "OK");
  }

  /** Creates an accepted asynchronous payment response awaiting callback. */
  public static BillerPaymentResponse accepted(String message) {
    return new BillerPaymentResponse(BillerPaymentOutcome.ACCEPTED, null, null, message);
  }

  /** Creates a rejected payment response with an error code and reason. */
  public static BillerPaymentResponse rejected(String errorCode, String message) {
    return new BillerPaymentResponse(BillerPaymentOutcome.REJECTED, null, errorCode, message);
  }

  /** Creates an unknown response when confirmation could not be obtained. */
  public static BillerPaymentResponse unknown(String errorCode, String message) {
    return new BillerPaymentResponse(BillerPaymentOutcome.UNKNOWN, null, errorCode, message);
  }
}