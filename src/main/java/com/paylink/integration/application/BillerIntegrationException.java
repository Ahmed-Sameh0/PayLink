package com.paylink.integration.application;

/** Thrown when a biller integration request cannot be dispatched or configured. */
public class BillerIntegrationException extends RuntimeException {

  /** Creates an exception with a descriptive message. */
  public BillerIntegrationException(String message) {
    super(message);
  }

  /** Creates an exception with a descriptive message and cause. */
  public BillerIntegrationException(String message, Throwable cause) {
    super(message, cause);
  }
}