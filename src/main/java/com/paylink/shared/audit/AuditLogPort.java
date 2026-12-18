package com.paylink.shared.audit;

/** Append-only audit trail. There is deliberately no update or delete operation. */
public interface AuditLogPort {

  void record(AuditRecord record);
}
