package com.paylink.accounts.support;

import com.paylink.shared.audit.AuditLogPort;
import com.paylink.shared.audit.AuditRecord;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class InMemoryAuditLog implements AuditLogPort {

  private final List<AuditRecord> records = new CopyOnWriteArrayList<>();

  @Override
  public void record(AuditRecord record) {
    records.add(record);
  }

  public List<AuditRecord> records() {
    return List.copyOf(records);
  }
}
