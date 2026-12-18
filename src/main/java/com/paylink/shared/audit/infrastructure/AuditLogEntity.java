package com.paylink.shared.audit.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** Append-only table: @Immutable makes Hibernate refuse updates. */
@Entity
@Immutable
@Table(name = "audit_logs")
public class AuditLogEntity {

  @Id
  @Column(name = "audit_id", nullable = false)
  private UUID id;

  @Column(name = "actor_id", length = 64)
  private String actorId;

  @Column(name = "actor_type", nullable = false, length = 20)
  private String actorType;

  @Column(nullable = false, length = 60)
  private String action;

  @Column(name = "entity_type", nullable = false, length = 40)
  private String entityType;

  @Column(name = "entity_id", nullable = false, length = 64)
  private String entityId;

  @Column(nullable = false, length = 1000)
  private String reason;

  @Column(length = 2000)
  private String metadata;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected AuditLogEntity() {}

  public AuditLogEntity(
      UUID id,
      String actorId,
      String actorType,
      String action,
      String entityType,
      String entityId,
      String reason,
      String metadata,
      Instant createdAt) {
    this.id = id;
    this.actorId = actorId;
    this.actorType = actorType;
    this.action = action;
    this.entityType = entityType;
    this.entityId = entityId;
    this.reason = reason;
    this.metadata = metadata;
    this.createdAt = createdAt;
  }
}
