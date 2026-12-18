package com.paylink.integration.domain;

/** Outcome returned by a biller adapter after attempting a payment. */
public enum BillerPaymentOutcome {
  CONFIRMED,
  ACCEPTED,
  REJECTED,
  UNKNOWN
}