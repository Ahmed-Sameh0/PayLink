package com.paylink.notification.application.service;

import com.paylink.notification.application.event.PaymentNotificationEvent;
import com.paylink.notification.application.ports.DeliveryResult;
import com.paylink.notification.application.ports.NotificationRepository;
import com.paylink.notification.application.ports.NotificationSender;
import com.paylink.notification.application.ports.PaymentEventObserver;
import com.paylink.notification.application.template.NotificationTemplate;
import com.paylink.notification.application.template.NotificationTemplateEngine;
import com.paylink.notification.domain.Notification;
import com.paylink.notification.domain.NotificationChannel;
import com.paylink.notification.domain.NotificationStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class NotificationDispatcher implements PaymentEventObserver {

    public static final int DEFAULT_MAX_RETRIES = 3;

    private final NotificationRepository repository;
    private final NotificationTemplateEngine templateEngine;
    private final Map<NotificationChannel, NotificationSender> sendersByChannel;
    private final int maxRetries;
    private final Clock clock;

    public NotificationDispatcher(
            NotificationRepository repository,
            NotificationTemplateEngine templateEngine,
            List<NotificationSender> senders) {
        this(repository, templateEngine, senders, DEFAULT_MAX_RETRIES, Clock.systemUTC());
    }

    public NotificationDispatcher(
            NotificationRepository repository,
            NotificationTemplateEngine templateEngine,
            List<NotificationSender> senders,
            int maxRetries,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.templateEngine = Objects.requireNonNull(templateEngine, "templateEngine must not be null");
        Objects.requireNonNull(senders, "senders must not be null");
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries must not be negative");
        }
        this.maxRetries = maxRetries;
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.sendersByChannel = new EnumMap<>(NotificationChannel.class);
        for (NotificationSender sender : senders) {
            Objects.requireNonNull(sender, "sender must not be null");
            NotificationChannel channel = Objects.requireNonNull(sender.channel(), "sender channel must not be null");
            if (this.sendersByChannel.putIfAbsent(channel, sender) != null) {
                throw new IllegalArgumentException("Duplicate sender registered for channel: " + channel);
            }
        }
    }

    @Override
    public void onPaymentEvent(PaymentNotificationEvent event) {
        handle(event);
    }

    public List<Notification> handle(PaymentNotificationEvent event) {
        Objects.requireNonNull(event, "event must not be null");
        NotificationTemplate template = templateEngine.render(event);
        List<Notification> results = new ArrayList<>();

        if (hasText(event.customerPhone())) {
            results.add(createAndSend(event, NotificationChannel.SMS, event.customerPhone(), template));
        }
        if (hasText(event.deviceToken())) {
            results.add(createAndSend(event, NotificationChannel.PUSH, event.deviceToken(), template));
        }
        if (hasText(event.customerEmail()) && sendersByChannel.containsKey(NotificationChannel.EMAIL)) {
            results.add(createAndSend(event, NotificationChannel.EMAIL, event.customerEmail(), template));
        }

        return results;
    }

    public List<Notification> retryPendingNotifications() {
        List<Notification> pending = repository.findByStatus(NotificationStatus.RETRY_PENDING);
        List<Notification> processed = new ArrayList<>();
        for (Notification notification : pending) {
            if (notification.canRetry()) {
                processed.add(attemptDelivery(notification));
            }
        }
        return processed;
    }

    private Notification createAndSend(
            PaymentNotificationEvent event,
            NotificationChannel channel,
            String recipientAddress,
            NotificationTemplate template) {
        Notification notification = Notification.create(
                event.paymentReference(),
                event.customerId(),
                channel,
                recipientAddress,
                event.eventType(),
                template.subject(),
                template.body(),
                maxRetries,
                clock.instant());
        notification = repository.save(notification);
        return attemptDelivery(notification);
    }

    private Notification attemptDelivery(Notification notification) {
        Instant now = clock.instant();
        NotificationSender sender = sendersByChannel.get(notification.getChannel());
        if (sender == null) {
            notification.recordFailure(
                    "No sender registered for channel: " + notification.getChannel(),
                    now);
            return repository.save(notification);
        }

        DeliveryResult result;
        try {
            result = sender.send(notification);
        } catch (RuntimeException ex) {
            result = DeliveryResult.failed(ex.getMessage());
        }

        if (result != null && result.success()) {
            notification.markSent(now);
        } else {
            String reason = (result == null) ? "Sender returned null result" : result.errorMessage();
            notification.recordFailure(reason, now);
        }
        return repository.save(notification);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}