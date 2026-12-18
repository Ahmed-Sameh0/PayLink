package com.paylink.notification.infrastructure.sender;

import com.paylink.notification.application.ports.DeliveryResult;
import com.paylink.notification.application.ports.NotificationSender;
import com.paylink.notification.domain.Notification;
import com.paylink.notification.domain.NotificationChannel;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Simulated notification sender that logs outgoing messages for local and demo environments. */
public class LoggingNotificationSender implements NotificationSender {

  private static final Logger log = LoggerFactory.getLogger(LoggingNotificationSender.class);
  private final NotificationChannel channel;

  /** Creates a logging sender for the given channel. */
  public LoggingNotificationSender(NotificationChannel channel) {
    this.channel = Objects.requireNonNull(channel, "channel must not be null");
  }

  @Override
  public NotificationChannel channel() {
    return channel;
  }

  @Override
  public DeliveryResult send(Notification notification) {
    log.info(
        "Simulated {} notification sent for payment {} to {}: {} | {}",
        channel,
        notification.getPaymentReference(),
        notification.getRecipientAddress(),
        notification.getSubject(),
        notification.getBody());
    return DeliveryResult.ok();
  }
}
