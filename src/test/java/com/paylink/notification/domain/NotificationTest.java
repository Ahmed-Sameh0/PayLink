package com.paylink.notification.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class NotificationTest {

    private static final Instant NOW = Instant.parse("2026-12-18T12:00:00Z");

    private Notification newSmsNotification(int maxRetries) {
        return Notification.create(
                "PAY-100",
                "CUST-1",
                NotificationChannel.SMS,
                "01000000000",
                NotificationEventType.PAYMENT_COMPLETED,
                "Payment Completed",
                "Paid 350.00 EGP",
                maxRetries,
                NOW);
    }

    @Test
    void newNotificationStartsPending() {
        Notification notification = newSmsNotification(3);
        assertEquals(NotificationStatus.PENDING, notification.getStatus());
        assertEquals(0, notification.getAttemptCount());
        assertEquals(0, notification.getRetryCount());
        assertFalse(notification.canRetry());
    }

    @Test
    void markSentTransitionsPendingToSent() {
        Notification notification = newSmsNotification(3);
        notification.markSent(NOW.plusSeconds(1));

        assertEquals(NotificationStatus.SENT, notification.getStatus());
        assertEquals(1, notification.getAttemptCount());
        assertEquals(0, notification.getRetryCount());
        assertNotNull(notification.getSentAt());
        assertNull(notification.getLastError());
    }

    @Test
    void marksUndeliveredAfterInitialFailureAndThreeRetries() {
        Notification notification = newSmsNotification(3);

        notification.recordFailure("Gateway down", NOW.plusSeconds(1));
        assertEquals(NotificationStatus.RETRY_PENDING, notification.getStatus());
        assertEquals(1, notification.getAttemptCount());
        assertEquals(0, notification.getRetryCount());
        assertTrue(notification.canRetry());

        notification.recordFailure("Timeout", NOW.plusSeconds(2));
        assertEquals(NotificationStatus.RETRY_PENDING, notification.getStatus());
        assertEquals(2, notification.getAttemptCount());
        assertEquals(1, notification.getRetryCount());

        notification.recordFailure("Timeout", NOW.plusSeconds(3));
        assertEquals(NotificationStatus.RETRY_PENDING, notification.getStatus());
        assertEquals(3, notification.getAttemptCount());
        assertEquals(2, notification.getRetryCount());

        notification.recordFailure("Still down", NOW.plusSeconds(4));
        assertEquals(NotificationStatus.UNDELIVERED, notification.getStatus());
        assertEquals(4, notification.getAttemptCount());
        assertEquals(3, notification.getRetryCount());
        assertEquals("Still down", notification.getLastError());
        assertFalse(notification.canRetry());
    }

    @Test
    void succeedsOnRetryAndClearsLastError() {
        Notification notification = newSmsNotification(3);

        notification.recordFailure("Temporary error", NOW.plusSeconds(1));
        notification.markSent(NOW.plusSeconds(2));

        assertEquals(NotificationStatus.SENT, notification.getStatus());
        assertEquals(2, notification.getAttemptCount());
        assertEquals(1, notification.getRetryCount());
        assertNull(notification.getLastError());
    }

    @Test
    void zeroMaxRetriesGoesStraightToUndelivered() {
        Notification notification = newSmsNotification(0);
        notification.recordFailure("Immediate failure", NOW.plusSeconds(1));

        assertEquals(NotificationStatus.UNDELIVERED, notification.getStatus());
        assertEquals(1, notification.getAttemptCount());
        assertEquals(0, notification.getRetryCount());
    }

    @Test
    void terminalStatusesRejectFurtherTransitions() {
        Notification sent = newSmsNotification(3);
        sent.markSent(NOW.plusSeconds(1));
        assertThrows(IllegalStateException.class, () -> sent.recordFailure("late error", NOW.plusSeconds(2)));
        assertThrows(IllegalStateException.class, () -> sent.markSent(NOW.plusSeconds(2)));

        Notification undelivered = newSmsNotification(0);
        undelivered.recordFailure("down", NOW.plusSeconds(1));
        assertThrows(IllegalStateException.class, () -> undelivered.recordFailure("again", NOW.plusSeconds(2)));
        assertThrows(IllegalStateException.class, () -> undelivered.markSent(NOW.plusSeconds(2)));
    }
}