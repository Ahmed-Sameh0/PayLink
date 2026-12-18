package com.paylink.notification.infrastructure.event;

import com.paylink.accounts.application.AccountQueries;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.notification.application.event.PaymentNotificationEvent;
import com.paylink.notification.application.ports.PaymentEventObserver;
import com.paylink.notification.domain.NotificationEventType;
import com.paylink.payment.application.event.PaymentLifecycleEvent;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Bridges payment Spring events to the notification observer without coupling core modules. */
@Component
public class PaymentLifecycleEventListener {

  private static final Logger log = LoggerFactory.getLogger(PaymentLifecycleEventListener.class);

  private final PaymentEventObserver paymentEventObserver;
  private final ObjectProvider<AccountQueries> accountQueriesProvider;

  /** Creates the listener wiring payment events to the notification observer. */
  public PaymentLifecycleEventListener(
      PaymentEventObserver paymentEventObserver,
      ObjectProvider<AccountQueries> accountQueriesProvider) {
    this.paymentEventObserver =
        Objects.requireNonNull(paymentEventObserver, "paymentEventObserver must not be null");
    this.accountQueriesProvider =
        Objects.requireNonNull(accountQueriesProvider, "accountQueriesProvider must not be null");
  }

  /** Converts a payment lifecycle event into a notification event and dispatches it safely. */
  @EventListener
  public void onPaymentLifecycleEvent(PaymentLifecycleEvent event) {
    if (event == null) {
      return;
    }
    try {
      String phone = null;
      String email = null;
      AccountQueries accountQueries = accountQueriesProvider.getIfAvailable();
      if (accountQueries != null) {
        try {
          AccountHolder holder = accountQueries.get(UUID.fromString(event.customerId()));
          phone = holder.getPhone();
          email = holder.getEmail();
        } catch (RuntimeException ex) {
          log.warn(
              "Could not resolve contact details for customer {}: {}",
              event.customerId(),
              ex.getMessage());
        }
      }

      PaymentNotificationEvent notificationEvent = new PaymentNotificationEvent(
          mapEventType(event.type()),
          event.paymentReference(),
          event.customerId(),
          phone,
          null,
          email,
          event.billerCode(),
          event.billAmount(),
          event.feeAmount(),
          event.totalAmount(),
          event.reason(),
          event.occurredAt());
      paymentEventObserver.onPaymentEvent(notificationEvent);
    } catch (RuntimeException ex) {
      log.error(
          "Notification dispatch failed for payment {}: {}",
          event.paymentReference(),
          ex.getMessage());
    }
  }

  private static NotificationEventType mapEventType(PaymentLifecycleEvent.Type type) {
    return switch (type) {
      case COMPLETED -> NotificationEventType.PAYMENT_COMPLETED;
      case FAILED -> NotificationEventType.PAYMENT_FAILED;
      case PROCESSING -> NotificationEventType.PAYMENT_PROCESSING;
      case REFUNDED -> NotificationEventType.PAYMENT_REFUNDED;
    };
  }
}
