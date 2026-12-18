package com.paylink.shared.audit.infrastructure;

import com.paylink.shared.audit.AuditLogPort;
import com.paylink.shared.audit.AuditRecord;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Joins the caller's transaction, so a rolled-back money movement leaves no audit record behind. */
@Component
public class AuditLogAdapter implements AuditLogPort {

  private final SpringDataAuditLogRepository repository;

  public AuditLogAdapter(SpringDataAuditLogRepository repository) {
    this.repository = repository;
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRED)
  public void record(AuditRecord r) {
    repository.save(
        new AuditLogEntity(
            UUID.randomUUID(),
            r.actorId(),
            r.actorType().name(),
            r.action(),
            r.entityType(),
            r.entityId(),
            r.reason(),
            r.metadata(),
            r.occurredAt()));
  }
}
