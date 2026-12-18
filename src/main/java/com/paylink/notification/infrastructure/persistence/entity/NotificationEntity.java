package com.paylink.notification.infrastructure.persistence.entity;

import com.paylink.notification.domain.Notification;
import com.paylink.notification.domain.NotificationChannel;
import com.paylink.notification.domain.NotificationEventType;
import com.paylink.notification.domain.NotificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** JPA entity mapped to the {@code notifications} table. */
@Entity
@Table(name = "notifications")
public class NotificationEntity {

  @Id
  @Column(name = "id", nullable = false)
  private UUID id;

  @Column(name = "payment_reference", nullable = false, length = 100)
  private String paymentReference;

  @Column(name = "customer_id", nullable = false, length = 100)
  private String customerId;

  @Enumerated(EnumType.STRING)
  @Column(name = "channel", nullable = false, length = 20)
  private NotificationChannel channel;

  @Column(name = "recipient_address", nullable = false, length = 255)
  private String recipientAddress;

  @Enumerated(EnumType.STRING)
  @Column(name = "event_type", nullable = false, length = 40)
  private NotificationEventType eventType;

  @Column(name = "subject", nullable = false, length = 255)
  private String subject;

  @Column(name = "body", nullable = false, length = 2000)
  private String body;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 30)
  private NotificationStatus status;

  @Column(name = "attempt_count", nullable = false)
  private int attemptCount;

  @Column(name = "retry_count", nullable = false)
  private int retryCount;

  @Column(name = "max_retries", nullable = false)
  private int maxRetries;

  @Column(name = "last_error", length = 1000)
  private String lastError;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "sent_at")
  private Instant sentAt;

  /** Required by JPA. */
  protected NotificationEntity() {}

  /** Converts a domain {@link Notification} to a persistence entity. */
  public static NotificationEntity fromDomain(Notification notification) {
    NotificationEntity entity = new NotificationEntity();
    entity.id = notification.getId();
    entity.paymentReference = truncate(notification.getPaymentReference(), 100);
    entity.customerId = truncate(notification.getCustomerId(), 100);
    entity.channel = notification.getChannel();
    entity.recipientAddress = truncate(notification.getRecipientAddress(), 255);
    entity.eventType = notification.getEventType();
    entity.subject = truncate(notification.getSubject(), 255);
    entity.body = truncate(notification.getBody(), 2000);
    entity.status = notification.getStatus();
    entity.attemptCount = notification.getAttemptCount();
    entity.retryCount = notification.getRetryCount();
    entity.maxRetries = notification.getMaxRetries();
    entity.lastError = truncate(notification.getLastError(), 1000);
    entity.createdAt = notification.getCreatedAt();
    entity.updatedAt = notification.getUpdatedAt();
    entity.sentAt = notification.getSentAt();
    return entity;
  }

  /** Reconstitutes the domain {@link Notification} from this entity. */
  public Notification toDomain() {
    return Notification.reconstitute(
        id,
        paymentReference,
        customerId,
        channel,
        recipientAddress,
        eventType,
        subject,
        body,
        status,
        attemptCount,
        retryCount,
        maxRetries,
        lastError,
        createdAt,
        updatedAt,
        sentAt);
  }

  private static String truncate(String value, int maxLength) {
    if (value == null || value.length() <= maxLength) {
      return value;
    }
    return value.substring(0, maxLength);
  }
}
