package com.paylink.notification.application.ports;

import com.paylink.notification.domain.Notification;
import com.paylink.notification.domain.NotificationChannel;

public interface NotificationSender {

    NotificationChannel channel();

    DeliveryResult send(Notification notification);
}