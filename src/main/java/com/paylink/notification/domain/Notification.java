package com.paylink.notification.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Notification {

    private final UUID id;
    private final String paymentReference;
    private final String customerId;
    private final NotificationChannel channel;
    private final String recipientAddress;
    private final NotificationEventType eventType;
    private final String subject;
    private final String body;
    private final int maxRetries;
    private final Instant createdAt;

    private NotificationStatus status;
    private int attemptCount;
    private int retryCount;
    private String lastError;
    private Instant updatedAt;
    private Instant sentAt;

    private Notification(
            UUID id,
            String paymentReference,
            String customerId,
            NotificationChannel channel,
            String recipientAddress,
            NotificationEventType eventType,
            String subject,
            String body,
            NotificationStatus status,
            int attemptCount,
            int retryCount,
            int maxRetries,
            String lastError,
            Instant createdAt,
            Instant updatedAt,
            Instant sentAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.paymentReference = requireNonBlank(paymentReference, "paymentReference");
        this.customerId = requireNonBlank(customerId, "customerId");
        this.channel = Objects.requireNonNull(channel, "channel must not be null");
        this.recipientAddress = requireNonBlank(recipientAddress, "recipientAddress");
        this.eventType = Objects.requireNonNull(eventType, "eventType must not be null");
        this.subject = requireNonBlank(subject, "subject");
        this.body = requireNonBlank(body, "body");
        this.status = Objects.requireNonNull(status, "status must not be null");
        if (attemptCount < 0) {
            throw new IllegalArgumentException("attemptCount must not be negative");
        }
        if (retryCount < 0) {
            throw new IllegalArgumentException("retryCount must not be negative");
        }
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries must not be negative");
        }
        this.attemptCount = attemptCount;
        this.retryCount = retryCount;
        this.maxRetries = maxRetries;
        this.lastError = lastError;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        this.sentAt = sentAt;
    }

    public static Notification create(
            String paymentReference,
            String customerId,
            NotificationChannel channel,
            String recipientAddress,
            NotificationEventType eventType,
            String subject,
            String body,
            int maxRetries,
            Instant now) {
        return new Notification(
                UUID.randomUUID(),
                paymentReference,
                customerId,
                channel,
                recipientAddress,
                eventType,
                subject,
                body,
                NotificationStatus.PENDING,
                0,
                0,
                maxRetries,
                null,
                now,
                now,
                null);
    }

    public static Notification reconstitute(
            UUID id,
            String paymentReference,
            String customerId,
            NotificationChannel channel,
            String recipientAddress,
            NotificationEventType eventType,
            String subject,
            String body,
            NotificationStatus status,
            int attemptCount,
            int retryCount,
            int maxRetries,
            String lastError,
            Instant createdAt,
            Instant updatedAt,
            Instant sentAt) {
        return new Notification(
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

    public void markSent(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        ensureNotTerminal();
        if (this.status == NotificationStatus.RETRY_PENDING) {
            this.retryCount++;
        }
        this.attemptCount++;
        this.status = NotificationStatus.SENT;
        this.sentAt = now;
        this.lastError = null;
        this.updatedAt = now;
    }

    public void recordFailure(String errorMessage, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        ensureNotTerminal();
        boolean isRetry = this.status == NotificationStatus.RETRY_PENDING;
        this.attemptCount++;
        if (isRetry) {
            this.retryCount++;
        }
        this.lastError = (errorMessage == null || errorMessage.isBlank())
                ? "Unknown delivery error"
                : errorMessage;
        this.updatedAt = now;
        this.status = (this.retryCount >= this.maxRetries)
                ? NotificationStatus.UNDELIVERED
                : NotificationStatus.RETRY_PENDING;
    }

    public boolean canRetry() {
        return this.status == NotificationStatus.RETRY_PENDING && this.retryCount < this.maxRetries;
    }

    private void ensureNotTerminal() {
        if (this.status == NotificationStatus.SENT || this.status == NotificationStatus.UNDELIVERED) {
            throw new IllegalStateException("Notification is already in terminal status: " + this.status);
        }
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }

    public UUID getId() {
        return id;
    }

    public String getPaymentReference() {
        return paymentReference;
    }

    public String getCustomerId() {
        return customerId;
    }

    public NotificationChannel getChannel() {
        return channel;
    }

    public String getRecipientAddress() {
        return recipientAddress;
    }

    public NotificationEventType getEventType() {
        return eventType;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}