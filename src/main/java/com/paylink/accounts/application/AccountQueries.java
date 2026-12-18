package com.paylink.accounts.application;

import com.paylink.accounts.application.exception.AccountNotFoundException;
import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.VerificationLevel;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

/** Read-only view of accounts for other modules (Fraud Checks reads level and block status). */
public class AccountQueries {

  private final AccountRepository accounts;
  private final Clock clock;

  public AccountQueries(AccountRepository accounts, Clock clock) {
    this.accounts = Objects.requireNonNull(accounts);
    this.clock = Objects.requireNonNull(clock);
  }

  public AccountHolder get(UUID accountId) {
    return accounts.findById(accountId).orElseThrow(() -> new AccountNotFoundException("Account not found"));
  }

  public VerificationLevel verificationLevelOf(UUID accountId) {
    return get(accountId).getVerificationLevel();
  }

  public boolean isBlocked(UUID accountId) {
    return get(accountId).isBlocked(clock.instant());
  }
}
