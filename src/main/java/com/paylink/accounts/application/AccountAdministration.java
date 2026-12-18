package com.paylink.accounts.application;

import com.paylink.accounts.application.exception.AccountNotFoundException;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.application.ports.UnitOfWork;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.AccountRole;
import com.paylink.accounts.domain.BlockSource;
import com.paylink.shared.audit.ActorType;
import com.paylink.shared.audit.AuditLogPort;
import com.paylink.shared.audit.AuditRecord;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Admin and support actions on accounts (US-2, US-21). Each one is audited with who/when/why. */
public class AccountAdministration {

  private final AccountRepository accounts;
  private final AuditLogPort audit;
  private final Clock clock;
  private final UnitOfWork unitOfWork;

  public AccountAdministration(AccountRepository accounts, AuditLogPort audit, Clock clock) {
    this(accounts, audit, clock, new UnitOfWork() {
      @Override
      public <T> T execute(java.util.function.Supplier<T> work) {
        return work.get();
      }
    });
  }

  /** The account change and its audit record commit or roll back together. */
  public AccountAdministration(
      AccountRepository accounts, AuditLogPort audit, Clock clock, UnitOfWork unitOfWork) {
    this.accounts = Objects.requireNonNull(accounts);
    this.audit = Objects.requireNonNull(audit);
    this.clock = Objects.requireNonNull(clock);
    this.unitOfWork = Objects.requireNonNull(unitOfWork);
  }

  public void upgradeToVerified(UUID adminId, UUID customerId, String reason) {
    requireReason(reason);
    requireRole(adminId, AccountRole.ADMIN);
    unitOfWork.execute(() -> {
      AccountHolder customer = find(customerId);
      customer.upgradeToVerified();
      accounts.save(customer);
      record(adminId.toString(), ActorType.USER, "CUSTOMER_VERIFIED", customerId, reason);
      return null;
    });
  }

  public void block(UUID actorId, UUID targetId, String reason) {
    requireReason(reason);
    requireRole(actorId, AccountRole.SUPPORT, AccountRole.ADMIN);
    unitOfWork.execute(() -> {
      AccountHolder target = find(targetId);
      target.block(BlockSource.SUPPORT, reason, clock.instant(), null);
      accounts.save(target);
      record(actorId.toString(), ActorType.USER, "ACCOUNT_BLOCKED", targetId, reason);
      return null;
    });
  }

  /** Lifts every active block, including a velocity block, immediately. */
  public void unblock(UUID actorId, UUID targetId, String reason) {
    requireReason(reason);
    requireRole(actorId, AccountRole.SUPPORT, AccountRole.ADMIN);
    unitOfWork.execute(() -> {
      AccountHolder target = find(targetId);
      target.unblock(clock.instant());
      accounts.save(target);
      record(actorId.toString(), ActorType.USER, "ACCOUNT_UNBLOCKED", targetId, reason);
      return null;
    });
  }

  /** Called by the velocity rule in Fraud Checks: more than 5 payments in 60 seconds. */
  public void blockForVelocity(UUID accountId, Duration duration, String reason) {
    unitOfWork.execute(() -> {
      AccountHolder target = find(accountId);
      Instant now = clock.instant();
      target.block(BlockSource.VELOCITY, reason, now, now.plus(duration));
      accounts.save(target);
      record(null, ActorType.SYSTEM, "ACCOUNT_BLOCKED_VELOCITY", accountId, reason);
      return null;
    });
  }

  private static void requireReason(String reason) {
    if (reason == null || reason.isBlank()) {
      throw new IllegalArgumentException("a reason is required");
    }
  }

  private void requireRole(UUID actorId, AccountRole... allowed) {
    AccountHolder actor = find(actorId);
    for (AccountRole role : allowed) {
      if (actor.getRole() == role) {
        return;
      }
    }
    throw new NotAuthorizedException("Your role is not allowed to do this");
  }

  private AccountHolder find(UUID id) {
    return accounts.findById(id).orElseThrow(() -> new AccountNotFoundException("Account not found: " + id));
  }

  private void record(String actorId, ActorType type, String action, UUID target, String reason) {
    audit.record(new AuditRecord(actorId, type, action, "ACCOUNT", target.toString(), reason, null,
        clock.instant()));
  }
}
