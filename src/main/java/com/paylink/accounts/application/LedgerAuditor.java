package com.paylink.accounts.application;

import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.shared.audit.ActorType;
import com.paylink.shared.audit.AuditLogPort;
import com.paylink.shared.audit.AuditRecord;
import java.time.Clock;
import java.util.List;
import java.util.Objects;

/** Writes exactly one audit record per ledger entry (NFR-A1: no unlogged money movement). */
class LedgerAuditor {

  private final AuditLogPort audit;
  private final Clock clock;

  LedgerAuditor(AuditLogPort audit, Clock clock) {
    this.audit = Objects.requireNonNull(audit);
    this.clock = Objects.requireNonNull(clock);
  }

  void system(List<LedgerEntry> entries, String reason) {
    write(entries, ActorType.SYSTEM, null, reason);
  }

  void user(List<LedgerEntry> entries, String actorId, String reason) {
    write(entries, ActorType.USER, actorId, reason);
  }

  private void write(List<LedgerEntry> entries, ActorType type, String actorId, String reason) {
    for (LedgerEntry entry : entries) {
      audit.record(
          new AuditRecord(
              actorId,
              type,
              "LEDGER_" + entry.getType(),
              "LEDGER_ENTRY",
              entry.getId().toString(),
              reason,
              "wallet=" + entry.getWalletId()
                  + ";bucket=" + entry.getBucket()
                  + ";direction=" + entry.getDirection()
                  + ";amount=" + entry.getAmount().getAmount().toPlainString()
                  + ";currency=" + entry.getAmount().getCurrency()
                  + ";ref=" + entry.getReference(),
              clock.instant()));
    }
  }
}
