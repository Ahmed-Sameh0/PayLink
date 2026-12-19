package com.paylink.accounts.application.exception;

public class PhoneAlreadyRegisteredException extends RuntimeException {
  public PhoneAlreadyRegisteredException(String message) {
    super(message);
  }
}
