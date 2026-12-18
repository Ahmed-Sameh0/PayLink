package com.paylink.notification.application.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.notification.application.event.PaymentNotificationEvent;
import com.paylink.notification.application.ports.DeliveryResult;
import com.paylink.notification.application.ports.NotificationRepository;
import com.paylink.notification.application.ports.NotificationSender;
import com.paylink.notification.application.template.NotificationTemplateEngine;
import com.paylink.notification.domain.Notification;
import com.paylink.notification.domain.NotificationChannel;
import com.paylink.notification.domain.NotificationEventType;
import com.paylink.notification.domain.NotificationStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class NotificationDispatcherTest {

    private static final Instant NOW = Instant.parse("2026-12-18T12:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    void completedPaymentSendsSmsAndPushWithExactDecimalAmounts() {
        InMemoryNotificationRepository repo = new InMemoryNotificationRepository();
        FakeSender sms = new FakeSender(NotificationChannel.SMS, n -> DeliveryResult.ok());
        FakeSender push = new FakeSender(NotificationChannel.PUSH, n -> DeliveryResult.ok());
        NotificationDispatcher dispatcher = new NotificationDispatcher(
                repo, new NotificationTemplateEngine(), List.of(sms, push), 3, FIXED_CLOCK);

        PaymentNotificationEvent event = new PaymentNotificationEvent(
                NotificationEventType.PAYMENT_COMPLETED,
                "PAY-100",
                "CUST-1",
                "01000000000",
                "dev-token-1",
                null,
                "ElectroCo",
                new BigDecimal("350.00"),
                new BigDecimal("2.50"),
                new BigDecimal("352.50"),
                null,
                NOW);

        List<Notification> notifications = dispatcher.handle(event);

        assertEquals(2, notifications.size());
        assertTrue(notifications.stream().allMatch(n -> n.getStatus() == NotificationStatus.SENT));
        assertTrue(notifications.get(0).getBody().contains("350.00 EGP"));
        assertTrue(notifications.get(0).getBody().contains("2.50 EGP"));
        assertTrue(notifications.get(0).getBody().contains("352.50 EGP"));
        assertTrue(notifications.get(0).getBody().contains("ElectroCo"));
        assertEquals(1, sms.calls.get());
        assertEquals(1, push.calls.get());
    }

    @Test
    void failedPaymentIncludesClearFailureReason() {
        InMemoryNotificationRepository repo = new InMemoryNotificationRepository();
        FakeSender sms = new FakeSender(NotificationChannel.SMS, n -> DeliveryResult.ok());
        FakeSender push = new FakeSender(NotificationChannel.PUSH, n -> DeliveryResult.ok());
        NotificationDispatcher dispatcher = new NotificationDispatcher(
                repo, new NotificationTemplateEngine(), List.of(sms, push), 3, FIXED_CLOCK);

        PaymentNotificationEvent event = new PaymentNotificationEvent(
                NotificationEventType.PAYMENT_FAILED,
                "PAY-200",
                "CUST-2",
                "01100000000",
                "dev-token-2",
                null,
                "AquaCo",
                new BigDecimal("120.00"),
                new BigDecimal("2.50"),
                new BigDecimal("122.50"),
                "Amount exceeds water bill",
                NOW);

        List<Notification> notifications = dispatcher.handle(event);

        assertEquals(2, notifications.size());
        assertTrue(notifications.get(0).getBody().contains("Amount exceeds water bill"));
        assertTrue(notifications.get(0).getBody().contains("AquaCo"));
    }

    @Test
    void processingAndRefundedTemplatesRenderProperly() {
        InMemoryNotificationRepository repo = new InMemoryNotificationRepository();
        FakeSender sms = new FakeSender(NotificationChannel.SMS, n -> DeliveryResult.ok());
        NotificationDispatcher dispatcher = new NotificationDispatcher(
                repo, new NotificationTemplateEngine(), List.of(sms), 3, FIXED_CLOCK);

        List<Notification> processing = dispatcher.handle(new PaymentNotificationEvent(
                NotificationEventType.PAYMENT_PROCESSING,
                "PAY-300",
                "CUST-3",
                "01200000000",
                null,
                null,
                "ElectroCo",
                new BigDecimal("200.00"),
                new BigDecimal("2.50"),
                new BigDecimal("202.50"),
                null,
                NOW));

        assertTrue(processing.get(0).getBody().contains("being processed"));
        assertTrue(processing.get(0).getBody().contains("held"));

        List<Notification> refunded = dispatcher.handle(new PaymentNotificationEvent(
                NotificationEventType.PAYMENT_REFUNDED,
                "PAY-301",
                "CUST-3",
                "01200000000",
                null,
                null,
                "AquaCo",
                new BigDecimal("90.00"),
                new BigDecimal("2.50"),
                new BigDecimal("92.50"),
                null,
                NOW));

        assertTrue(refunded.get(0).getBody().contains("refunded"));
        assertTrue(refunded.get(0).getBody().contains("92.50 EGP"));
    }

    @Test
    void smsProviderOutageDoesNotThrowAndMarksUndeliveredAfterThreeRetries() {
        InMemoryNotificationRepository repo = new InMemoryNotificationRepository();
        FakeSender sms = new FakeSender(NotificationChannel.SMS, n -> {
            throw new RuntimeException("SMS gateway down");
        });
        FakeSender push = new FakeSender(NotificationChannel.PUSH, n -> DeliveryResult.ok());
        NotificationDispatcher dispatcher = new NotificationDispatcher(
                repo, new NotificationTemplateEngine(), List.of(sms, push), 3, FIXED_CLOCK);

        PaymentNotificationEvent event = new PaymentNotificationEvent(
                NotificationEventType.PAYMENT_COMPLETED,
                "PAY-500",
                "CUST-5",
                "01500000000",
                "dev-token-5",
                null,
                "ElectroCo",
                new BigDecimal("100.00"),
                new BigDecimal("2.50"),
                new BigDecimal("102.50"),
                null,
                NOW);

        assertDoesNotThrow(() -> dispatcher.handle(event));

        List<Notification> stored = repo.findByPaymentReference("PAY-500");
        Notification smsNotification = stored.stream()
                .filter(n -> n.getChannel() == NotificationChannel.SMS)
                .findFirst()
                .orElseThrow();
        Notification pushNotification = stored.stream()
                .filter(n -> n.getChannel() == NotificationChannel.PUSH)
                .findFirst()
                .orElseThrow();

        assertEquals(NotificationStatus.SENT, pushNotification.getStatus());
        assertEquals(NotificationStatus.RETRY_PENDING, smsNotification.getStatus());
        assertEquals(0, smsNotification.getRetryCount());

        dispatcher.retryPendingNotifications();
        dispatcher.retryPendingNotifications();
        assertEquals(NotificationStatus.RETRY_PENDING, smsNotification.getStatus());
        assertEquals(2, smsNotification.getRetryCount());

        dispatcher.retryPendingNotifications();
        assertEquals(NotificationStatus.UNDELIVERED, smsNotification.getStatus());
        assertEquals(3, smsNotification.getRetryCount());
        assertEquals(4, smsNotification.getAttemptCount());
        assertEquals(4, sms.calls.get());
        assertEquals(1, push.calls.get());
    }

    @Test
    void smsRecoversOnSecondRetry() {
        InMemoryNotificationRepository repo = new InMemoryNotificationRepository();
        AtomicInteger attempt = new AtomicInteger();
        FakeSender sms = new FakeSender(NotificationChannel.SMS, n ->
                attempt.incrementAndGet() < 3
                        ? DeliveryResult.failed("Temporary 503")
                        : DeliveryResult.ok());
        NotificationDispatcher dispatcher = new NotificationDispatcher(
                repo, new NotificationTemplateEngine(), List.of(sms), 3, FIXED_CLOCK);

        dispatcher.handle(new PaymentNotificationEvent(
                NotificationEventType.PAYMENT_COMPLETED,
                "PAY-600",
                "CUST-6",
                "01012345678",
                null,
                null,
                "TopUpNet",
                new BigDecimal("50.00"),
                new BigDecimal("1.00"),
                new BigDecimal("51.00"),
                null,
                NOW));

        List<Notification> retry1 = dispatcher.retryPendingNotifications();
        assertEquals(NotificationStatus.RETRY_PENDING, retry1.get(0).getStatus());

        List<Notification> retry2 = dispatcher.retryPendingNotifications();
        assertEquals(NotificationStatus.SENT, retry2.get(0).getStatus());
        assertEquals(3, retry2.get(0).getAttemptCount());
        assertEquals(2, retry2.get(0).getRetryCount());
    }

    @Test
    void emailSentOnlyWhenEmailPresentAndSenderRegistered() {
        InMemoryNotificationRepository repo = new InMemoryNotificationRepository();
        FakeSender sms = new FakeSender(NotificationChannel.SMS, n -> DeliveryResult.ok());
        FakeSender email = new FakeSender(NotificationChannel.EMAIL, n -> DeliveryResult.ok());
        NotificationDispatcher dispatcher = new NotificationDispatcher(
                repo, new NotificationTemplateEngine(), List.of(sms, email), 3, FIXED_CLOCK);

        List<Notification> sent = dispatcher.handle(new PaymentNotificationEvent(
                NotificationEventType.PAYMENT_COMPLETED,
                "PAY-700",
                "CUST-7",
                "01011111111",
                null,
                "user@example.com",
                "ElectroCo",
                new BigDecimal("80.00"),
                new BigDecimal("2.50"),
                new BigDecimal("82.50"),
                null,
                NOW));

        assertEquals(2, sent.size());
        assertEquals(1, email.calls.get());
    }

    @Test
    void duplicateChannelSenderIsRejected() {
        InMemoryNotificationRepository repo = new InMemoryNotificationRepository();
        FakeSender sms1 = new FakeSender(NotificationChannel.SMS, n -> DeliveryResult.ok());
        FakeSender sms2 = new FakeSender(NotificationChannel.SMS, n -> DeliveryResult.ok());

        assertThrows(IllegalArgumentException.class, () -> new NotificationDispatcher(
                repo, new NotificationTemplateEngine(), List.of(sms1, sms2), 3, FIXED_CLOCK));
    }

    private static final class FakeSender implements NotificationSender {
        private final NotificationChannel channel;
        private final java.util.function.Function<Notification, DeliveryResult> behavior;
        private final AtomicInteger calls = new AtomicInteger();

        private FakeSender(
                NotificationChannel channel,
                java.util.function.Function<Notification, DeliveryResult> behavior) {
            this.channel = channel;
            this.behavior = behavior;
        }

        @Override
        public NotificationChannel channel() {
            return channel;
        }

        @Override
        public DeliveryResult send(Notification notification) {
            calls.incrementAndGet();
            return behavior.apply(notification);
        }
    }

    private static final class InMemoryNotificationRepository implements NotificationRepository {
        private final Map<UUID, Notification> store = new LinkedHashMap<>();

        @Override
        public Notification save(Notification notification) {
            store.put(notification.getId(), notification);
            return notification;
        }

        @Override
        public Optional<Notification> findById(UUID id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Notification> findByPaymentReference(String paymentReference) {
            return store.values().stream()
                    .filter(n -> n.getPaymentReference().equals(paymentReference))
                    .toList();
        }

        @Override
        public List<Notification> findByStatus(NotificationStatus status) {
            List<Notification> matched = new ArrayList<>();
            for (Notification n : store.values()) {
                if (n.getStatus() == status) {
                    matched.add(n);
                }
            }
            return matched;
        }
    }
}