package com.paylink.accounts.application;

import com.paylink.accounts.application.exception.AccountNotFoundException;
import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.domain.BlockSource;
import com.paylink.fraud.application.ports.AccountBlockPort;
import com.paylink.shared.audit.ActorType;
import com.paylink.shared.audit.AuditLogPort;
import com.paylink.shared.audit.AuditRecord;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class PaymentAccountBlockAdapter implements AccountBlockPort {

  private final AccountRepository accounts;
  private final AuditLogPort audit;
  private final Clock clock;

  public PaymentAccountBlockAdapter(AccountRepository accounts, AuditLogPort audit, Clock clock) {
    this.accounts = Objects.requireNonNull(accounts);
    this.audit = Objects.requireNonNull(audit);
    this.clock = Objects.requireNonNull(clock);
  }

  @Override
  public boolean isBlocked(String accountId, Instant now) {
    return find(accountId).isBlocked(now);
  }

  @Override
  public void blockUntil(String accountId, String source, Instant until, String reason) {
    UUID id = UUID.fromString(accountId);
    var account = find(accountId);
    Instant now = clock.instant();
    BlockSource blockSource = BlockSource.valueOf(source);
    account.block(blockSource, reason, now, until);
    accounts.save(account);
    audit.record(new AuditRecord(
        null,
        ActorType.SYSTEM,
        "ACCOUNT_BLOCKED_" + blockSource.name(),
        "ACCOUNT",
        id.toString(),
        reason,
        null,
        now));
  }

  private com.paylink.accounts.domain.AccountHolder find(String accountId) {
    return accounts.findById(UUID.fromString(accountId))
        .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountId));
  }
}
