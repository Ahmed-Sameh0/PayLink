package com.paylink.shared.audit;

import java.time.Instant;
import java.util.Objects;

/** An immutable "who, when, why" record for a money movement or an admin/support action. */
public record AuditRecord(
    String actorId,
    ActorType actorType,
    String action,
    String entityType,
    String entityId,
    String reason,
    String metadata,
    Instant occurredAt) {

  public AuditRecord {
    Objects.requireNonNull(actorType, "actorType cannot be null");
    Objects.requireNonNull(action, "action cannot be null");
    Objects.requireNonNull(entityType, "entityType cannot be null");
    Objects.requireNonNull(entityId, "entityId cannot be null");
    Objects.requireNonNull(reason, "reason cannot be null");
    Objects.requireNonNull(occurredAt, "occurredAt cannot be null");
    if (reason.isBlank()) {
      throw new IllegalArgumentException("an audit record needs a reason");
    }
    if (actorType == ActorType.USER && (actorId == null || actorId.isBlank())) {
      throw new IllegalArgumentException("a user action needs an actorId");
    }
  }
}
