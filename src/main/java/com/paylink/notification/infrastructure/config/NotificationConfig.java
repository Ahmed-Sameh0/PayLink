package com.paylink.notification.infrastructure.config;

import com.paylink.notification.application.ports.NotificationRepository;
import com.paylink.notification.application.ports.NotificationSender;
import com.paylink.notification.application.service.NotificationDispatcher;
import com.paylink.notification.application.template.NotificationTemplateEngine;
import com.paylink.notification.domain.NotificationChannel;
import com.paylink.notification.infrastructure.sender.LoggingNotificationSender;
import java.time.Clock;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires notification templates, channel senders, and dispatcher into Spring. */
@Configuration
public class NotificationConfig {

  /** Creates the notification message template engine. */
  @Bean
  public NotificationTemplateEngine notificationTemplateEngine() {
    return new NotificationTemplateEngine();
  }

  /** Creates the simulated SMS sender. */
  @Bean
  public NotificationSender smsNotificationSender() {
    return new LoggingNotificationSender(NotificationChannel.SMS);
  }

  /** Creates the simulated push sender. */
  @Bean
  public NotificationSender pushNotificationSender() {
    return new LoggingNotificationSender(NotificationChannel.PUSH);
  }

  /** Creates the simulated email sender. */
  @Bean
  public NotificationSender emailNotificationSender() {
    return new LoggingNotificationSender(NotificationChannel.EMAIL);
  }

  /** Creates the notification dispatcher serving as the {@code PaymentEventObserver} bean. */
  @Bean
  public NotificationDispatcher notificationDispatcher(
      NotificationRepository repository,
      NotificationTemplateEngine templateEngine,
      List<NotificationSender> senders,
      @Value("${paylink.notifications.max-retries:3}") int maxRetries) {
    return new NotificationDispatcher(
        repository, templateEngine, senders, maxRetries, Clock.systemUTC());
  }
}
