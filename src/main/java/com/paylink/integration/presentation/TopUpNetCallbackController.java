package com.paylink.integration.presentation;

import com.paylink.payment.application.payment.ReceiveTopUpNetCallback;
import com.paylink.payment.application.payment.TopUpNetCallbackResult;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Receives asynchronous payment result callbacks from TopUpNet. */
@RestController
@RequestMapping("/api/callbacks/topupnet")
public class TopUpNetCallbackController {

  private final ReceiveTopUpNetCallback receiveTopUpNetCallback;

  /** Creates the callback controller delegating to the payment use case. */
  public TopUpNetCallbackController(ReceiveTopUpNetCallback receiveTopUpNetCallback) {
    this.receiveTopUpNetCallback = Objects.requireNonNull(
        receiveTopUpNetCallback, "receiveTopUpNetCallback must not be null");
  }

  /** Processes a TopUpNet callback; duplicate event IDs are safely ignored. */
  @PostMapping
  public ResponseEntity<Map<String, String>> handleCallback(
      @RequestBody TopUpNetCallbackRequest request) {
    if (request == null || request.status() == null || request.status().isBlank()) {
      return ResponseEntity.badRequest().body(Map.of("error", "status is required"));
    }
    TopUpNetCallbackResult result;
    try {
      result = TopUpNetCallbackResult.valueOf(request.status().trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException ex) {
      return ResponseEntity.badRequest().body(Map.of("error", "invalid status value"));
    }

    try {
      receiveTopUpNetCallback.execute(request.eventId(), request.paymentReference(), result);
      return ResponseEntity.ok(Map.of("status", "ACCEPTED"));
    } catch (IllegalArgumentException ex) {
      String message = ex.getMessage() == null ? "Invalid callback request" : ex.getMessage();
      return ResponseEntity.badRequest().body(Map.of("error", message));
    } catch (IllegalStateException ex) {
      String message = ex.getMessage() == null ? "Callback state conflict" : ex.getMessage();
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", message));
    }
  }
}