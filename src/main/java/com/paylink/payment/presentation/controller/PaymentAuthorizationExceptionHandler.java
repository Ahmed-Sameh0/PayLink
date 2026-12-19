package com.paylink.payment.presentation.controller;

import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.presentation.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(
    assignableTypes = {
      PayBillController.class,
      RequeryPaymentController.class,
      ApproveRefundController.class
    })
public class PaymentAuthorizationExceptionHandler {

  @ExceptionHandler(NotAuthorizedException.class)
  ResponseEntity<ErrorResponse> forbidden(NotAuthorizedException exception) {
    return ResponseEntity.status(HttpStatus.FORBIDDEN)
        .body(new ErrorResponse("NOT_AUTHORIZED", exception.getMessage()));
  }
}
