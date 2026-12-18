package com.paylink.notification.presentation;

import com.paylink.notification.application.ports.NotificationRepository;
import com.paylink.notification.application.service.NotificationDispatcher;
import com.paylink.notification.domain.Notification;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes notification inspection and retry endpoints for demos and operations. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

  private final NotificationRepository repository;
  private final NotificationDispatcher dispatcher;

  /** Creates the notification REST controller. */
  public NotificationController(
      NotificationRepository repository, NotificationDispatcher dispatcher) {
    this.repository = Objects.requireNonNull(repository, "repository must not be null");
    this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher must not be null");
  }

  /** Returns all notifications recorded for the given payment reference. */
  @GetMapping("/payment/{paymentReference}")
  public ResponseEntity<List<NotificationResponse>> byPaymentReference(
      @PathVariable String paymentReference) {
    List<NotificationResponse> responses = repository.findByPaymentReference(paymentReference)
        .stream()
        .map(NotificationResponse::from)
        .toList();
    return ResponseEntity.ok(responses);
  }

  /** Retries all notifications currently marked {@code RETRY_PENDING}. */
  @PostMapping("/retry")
  public ResponseEntity<List<NotificationResponse>> retryPending() {
    List<NotificationResponse> responses = dispatcher.retryPendingNotifications().stream()
        .map(NotificationResponse::from)
        .toList();
    return ResponseEntity.ok(responses);
  }

  /** Read-only API representation of a notification record. */
  public record NotificationResponse(
      UUID id,
      String paymentReference,
      String channel,
      String recipientAddress,
      String eventType,
      String subject,
      String body,
      String status,
      int attemptCount,
      int retryCount,
      String lastError,
      Instant sentAt) {

    /** Maps a domain {@link Notification} to a response DTO. */
    public static NotificationResponse from(Notification notification) {
      return new NotificationResponse(
          notification.getId(),
          notification.getPaymentReference(),
          notification.getChannel().name(),
          notification.getRecipientAddress(),
          notification.getEventType().name(),
          notification.getSubject(),
          notification.getBody(),
          notification.getStatus().name(),
          notification.getAttemptCount(),
          notification.getRetryCount(),
          notification.getLastError(),
          notification.getSentAt());
    }
  }
}
