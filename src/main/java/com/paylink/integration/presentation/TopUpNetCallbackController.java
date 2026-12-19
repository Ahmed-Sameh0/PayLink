package com.paylink.integration.presentation;

import com.paylink.payment.application.payment.ReceiveTopUpNetCallback;
import com.paylink.payment.application.payment.TopUpNetCallbackResult;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Receives asynchronous payment result callbacks from TopUpNet. */
@RestController
@RequestMapping("/api/callbacks/topupnet")
public class TopUpNetCallbackController {

  private final ReceiveTopUpNetCallback receiveTopUpNetCallback;
  private final byte[] callbackSecret;

  /** Creates the callback controller delegating to the payment use case. */
  public TopUpNetCallbackController(
      ReceiveTopUpNetCallback receiveTopUpNetCallback,
      @Value("${paylink.billers.topupnet.callback-secret}") String callbackSecret) {
    this.receiveTopUpNetCallback = Objects.requireNonNull(
        receiveTopUpNetCallback, "receiveTopUpNetCallback must not be null");
    if (callbackSecret == null || callbackSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
      throw new IllegalArgumentException(
          "TopUpNet callback secret must contain at least 32 bytes");
    }
    this.callbackSecret = callbackSecret.getBytes(StandardCharsets.UTF_8);
  }

  /** Processes a TopUpNet callback; duplicate event IDs are safely ignored. */
  @PostMapping
  public ResponseEntity<Map<String, String>> handleCallback(
      @RequestBody TopUpNetCallbackRequest request,
      @RequestHeader(name = "X-TopUpNet-Callback-Secret", required = false) String secret) {
    if (secret == null
        || !MessageDigest.isEqual(
            callbackSecret, secret.getBytes(StandardCharsets.UTF_8))) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("error", "Invalid callback credentials"));
    }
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