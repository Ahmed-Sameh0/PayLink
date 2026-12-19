package com.paylink.notification.infrastructure.persistence.adapter;

import com.paylink.notification.application.ports.NotificationRepository;
import com.paylink.notification.domain.Notification;
import com.paylink.notification.domain.NotificationStatus;
import com.paylink.notification.infrastructure.persistence.entity.NotificationEntity;
import com.paylink.notification.infrastructure.persistence.repository.SpringDataNotificationRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** JPA-backed implementation of {@link NotificationRepository}. */
@Repository
public class NotificationRepositoryAdapter implements NotificationRepository {

  private final SpringDataNotificationRepository repository;

  /** Creates a repository adapter backed by Spring Data JPA. */
  public NotificationRepositoryAdapter(SpringDataNotificationRepository repository) {
    this.repository = Objects.requireNonNull(repository, "repository must not be null");
  }

  @Override
  public Notification save(Notification notification) {
    Objects.requireNonNull(notification, "notification must not be null");
    NotificationEntity saved = repository.save(NotificationEntity.fromDomain(notification));
    return saved.toDomain();
  }

  @Override
  public Optional<Notification> findById(UUID id) {
    return repository.findById(id).map(NotificationEntity::toDomain);
  }

  @Override
  public List<Notification> findByPaymentReference(String paymentReference) {
    return repository.findByPaymentReference(paymentReference).stream()
        .map(NotificationEntity::toDomain)
        .toList();
  }

  @Override
  public List<Notification> findByStatus(NotificationStatus status) {
    return repository.findByStatus(status).stream()
        .map(NotificationEntity::toDomain)
        .toList();
  }
}
