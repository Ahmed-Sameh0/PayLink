package com.paylink.accounts.application;

import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.application.ports.PasswordHasher;
import com.paylink.accounts.application.ports.UnitOfWork;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.AccountRole;
import com.paylink.shared.audit.ActorType;
import com.paylink.shared.audit.AuditLogPort;
import com.paylink.shared.audit.AuditRecord;
import java.time.Clock;
import java.util.Objects;

/** Creates the first administrator from explicit deployment configuration, once only. */
public class BootstrapAdministrator {

  private static final int MIN_PASSWORD_LENGTH = 8;

  private final AccountRepository accounts;
  private final PasswordHasher hasher;
  private final AuditLogPort audit;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  public BootstrapAdministrator(
      AccountRepository accounts,
      PasswordHasher hasher,
      AuditLogPort audit,
      UnitOfWork unitOfWork,
      Clock clock) {
    this.accounts = Objects.requireNonNull(accounts);
    this.hasher = Objects.requireNonNull(hasher);
    this.audit = Objects.requireNonNull(audit);
    this.unitOfWork = Objects.requireNonNull(unitOfWork);
    this.clock = Objects.requireNonNull(clock);
  }

  public AccountHolder execute(String fullName, String phone, String rawPassword) {
    if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
      throw new IllegalArgumentException(
          "bootstrap administrator password must be at least "
              + MIN_PASSWORD_LENGTH
              + " characters");
    }
    String normalizedPhone = AccountHolder.normalisePhone(phone);
    return unitOfWork.execute(
        () -> {
          var existing = accounts.findByPhone(normalizedPhone);
          if (existing.isPresent()) {
            AccountHolder account = existing.get();
            if (account.getRole() != AccountRole.ADMIN) {
              throw new NotAuthorizedException(
                  "Bootstrap phone is already registered to a non-administrator account");
            }
            return account;
          }
          AccountHolder admin =
              AccountHolder.registerStaff(
                  AccountRole.ADMIN, fullName, normalizedPhone, null, hasher.hash(rawPassword));
          accounts.save(admin);
          audit.record(
              new AuditRecord(
                  null,
                  ActorType.SYSTEM,
                  "BOOTSTRAP_ADMIN_CREATED",
                  "ACCOUNT",
                  admin.getId().toString(),
                  "Initial administrator provisioned from deployment configuration",
                  null,
                  clock.instant()));
          return admin;
        });
  }
}
