package com.paylink.notification.application.ports;

import com.paylink.notification.domain.Notification;
import com.paylink.notification.domain.NotificationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {

    Notification save(Notification notification);

    Optional<Notification> findById(UUID id);

    List<Notification> findByPaymentReference(String paymentReference);

    List<Notification> findByStatus(NotificationStatus status);
}