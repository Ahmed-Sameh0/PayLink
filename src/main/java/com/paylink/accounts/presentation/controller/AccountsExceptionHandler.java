package com.paylink.accounts.presentation.controller;

import com.paylink.accounts.application.exception.AccountNotFoundException;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.application.exception.PhoneAlreadyRegisteredException;
import com.paylink.accounts.application.exception.WalletNotFoundException;
import com.paylink.accounts.presentation.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Scoped to this module's controllers so it does not change how other modules report errors. */
@RestControllerAdvice(assignableTypes = {AccountsController.class, WalletsController.class})
public class AccountsExceptionHandler {

  @ExceptionHandler({AccountNotFoundException.class, WalletNotFoundException.class})
  ResponseEntity<ErrorResponse> notFound(RuntimeException e) {
    return error(HttpStatus.NOT_FOUND, "NOT_FOUND", e);
  }

  @ExceptionHandler(NotAuthorizedException.class)
  ResponseEntity<ErrorResponse> forbidden(RuntimeException e) {
    return error(HttpStatus.FORBIDDEN, "NOT_AUTHORIZED", e);
  }

  @ExceptionHandler(PhoneAlreadyRegisteredException.class)
  ResponseEntity<ErrorResponse> duplicatePhone(RuntimeException e) {
    return error(HttpStatus.CONFLICT, "PHONE_ALREADY_REGISTERED", e);
  }

  @ExceptionHandler({IllegalArgumentException.class, NullPointerException.class})
  ResponseEntity<ErrorResponse> badRequest(RuntimeException e) {
    return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", e);
  }

  @ExceptionHandler(IllegalStateException.class)
  ResponseEntity<ErrorResponse> conflict(RuntimeException e) {
    return error(HttpStatus.CONFLICT, "INVALID_STATE", e);
  }

  private static ResponseEntity<ErrorResponse> error(HttpStatus status, String code, RuntimeException e) {
    return ResponseEntity.status(status).body(new ErrorResponse(code, e.getMessage()));
  }
}
