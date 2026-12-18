package com.paylink.notification.infrastructure.event;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.paylink.accounts.application.AccountQueries;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.notification.application.event.PaymentNotificationEvent;
import com.paylink.notification.domain.NotificationEventType;
import com.paylink.payment.application.event.PaymentLifecycleEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

class PaymentLifecycleEventListenerTest {

  @Test
  void enrichesContactDetailsAndDispatchesCompletedEvent() {
    AccountHolder holder = AccountHolder.registerCustomer(
        "Test User", "+201001234567", "test@example.com", "hashed-pass");
    AccountQueries accountQueries = mock(AccountQueries.class);
    when(accountQueries.get(holder.getId())).thenReturn(holder);

    DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
    beanFactory.registerSingleton("accountQueries", accountQueries);

    AtomicReference<PaymentNotificationEvent> captured = new AtomicReference<>();
    PaymentLifecycleEventListener listener = new PaymentLifecycleEventListener(
        captured::set, beanFactory.getBeanProvider(AccountQueries.class));

    PaymentLifecycleEvent event = new PaymentLifecycleEvent(
        PaymentLifecycleEvent.Type.COMPLETED,
        "PAY-100",
        holder.getId().toString(),
        "ELECTROCO",
        new BigDecimal("100.00"),
        new BigDecimal("2.00"),
        new BigDecimal("102.00"),
        null,
        Instant.parse("2026-12-18T19:00:00Z"));

    listener.onPaymentLifecycleEvent(event);

    assertEquals(NotificationEventType.PAYMENT_COMPLETED, captured.get().eventType());
    assertEquals("PAY-100", captured.get().paymentReference());
    assertEquals("+201001234567", captured.get().customerPhone());
    assertEquals("test@example.com", captured.get().customerEmail());
    assertEquals(new BigDecimal("102.00"), captured.get().total());
  }

  @Test
  void dispatchesSafelyWithoutThrowingWhenAccountQueriesIsMissing() {
    DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
    AtomicReference<PaymentNotificationEvent> captured = new AtomicReference<>();
    PaymentLifecycleEventListener listener = new PaymentLifecycleEventListener(
        captured::set, beanFactory.getBeanProvider(AccountQueries.class));

    PaymentLifecycleEvent event = new PaymentLifecycleEvent(
        PaymentLifecycleEvent.Type.FAILED,
        "PAY-101",
        "not-a-uuid",
        "AQUACO",
        new BigDecimal("50.00"),
        new BigDecimal("1.00"),
        new BigDecimal("51.00"),
        "Biller refused",
        Instant.parse("2026-12-18T19:00:00Z"));

    assertDoesNotThrow(() -> listener.onPaymentLifecycleEvent(event));
    assertEquals(NotificationEventType.PAYMENT_FAILED, captured.get().eventType());
    assertNull(captured.get().customerPhone());
  }
}
