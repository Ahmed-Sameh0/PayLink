package com.paylink.accounts.application;

import com.paylink.accounts.application.exception.AccountNotFoundException;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.application.exception.PhoneAlreadyRegisteredException;
import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.application.ports.PasswordHasher;
import com.paylink.accounts.application.ports.UnitOfWork;
import com.paylink.accounts.application.ports.WalletRepository;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.AccountRole;
import com.paylink.accounts.domain.Wallet;
import com.paylink.shared.audit.ActorType;
import com.paylink.shared.audit.AuditLogPort;
import com.paylink.shared.audit.AuditRecord;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

/** US-1: registers customers (self-service) and agents (admin only); each gets an empty wallet. */
public class RegisterAccount {

  static final String CURRENCY = "EGP";
  private static final int MIN_PASSWORD_LENGTH = 8;

  private final AccountRepository accounts;
  private final WalletRepository wallets;
  private final PasswordHasher hasher;
  private final AuditLogPort audit;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  public RegisterAccount(
      AccountRepository accounts,
      WalletRepository wallets,
      PasswordHasher hasher,
      AuditLogPort audit,
      UnitOfWork unitOfWork,
      Clock clock) {
    this.accounts = Objects.requireNonNull(accounts);
    this.wallets = Objects.requireNonNull(wallets);
    this.hasher = Objects.requireNonNull(hasher);
    this.audit = Objects.requireNonNull(audit);
    this.unitOfWork = Objects.requireNonNull(unitOfWork);
    this.clock = Objects.requireNonNull(clock);
  }

  public record Registration(AccountHolder account, Wallet wallet) {}

  public Registration registerCustomer(
      String fullName, String phone, String email, String rawPassword) {
    String hash = hasher.hash(requireStrong(rawPassword));
    return unitOfWork.execute(
        () -> create(AccountHolder.registerCustomer(fullName, phone, email, hash)));
  }

  public Registration registerAgent(
      UUID adminId,
      String fullName,
      String phone,
      String email,
      String rawPassword,
      String terminalId) {
    AccountHolder admin =
        accounts.findById(adminId).orElseThrow(() -> new AccountNotFoundException("Unknown admin"));
    if (admin.getRole() != AccountRole.ADMIN) {
      throw new NotAuthorizedException("Only an admin can register agents");
    }
    String hash = hasher.hash(requireStrong(rawPassword));
    return unitOfWork.execute(
        () -> {
          Registration registration =
              create(AccountHolder.registerAgent(fullName, phone, email, hash, terminalId));
          audit.record(
              new AuditRecord(
                  adminId.toString(),
                  ActorType.USER,
                  "AGENT_REGISTERED",
                  "ACCOUNT",
                  registration.account().getId().toString(),
                  "Admin registered agent terminal " + terminalId,
                  null,
                  clock.instant()));
          return registration;
        });
  }

  private Registration create(AccountHolder account) {
    if (accounts.findByPhone(account.getPhone()).isPresent()) {
      throw new PhoneAlreadyRegisteredException("Phone number already registered");
    }
    accounts.save(account);
    Wallet wallet = Wallet.open(account.getId(), CURRENCY);
    wallets.save(wallet);
    return new Registration(account, wallet);
  }

  private static String requireStrong(String rawPassword) {
    if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
      throw new IllegalArgumentException(
          "password must be at least " + MIN_PASSWORD_LENGTH + " characters");
    }
    return rawPassword;
  }
}
