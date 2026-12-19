package com.paylink.notification.infrastructure.persistence.repository;

import com.paylink.notification.domain.NotificationStatus;
import com.paylink.notification.infrastructure.persistence.entity.NotificationEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data JPA repository for {@link NotificationEntity}. */
public interface SpringDataNotificationRepository extends JpaRepository<NotificationEntity, UUID> {

  List<NotificationEntity> findByPaymentReference(String paymentReference);

  List<NotificationEntity> findByStatus(NotificationStatus status);
}
