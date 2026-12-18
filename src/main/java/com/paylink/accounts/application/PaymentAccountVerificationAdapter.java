package com.paylink.accounts.application;

import com.paylink.accounts.application.exception.AccountNotFoundException;
import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.fraud.application.ports.AccountVerificationPort;
import com.paylink.shared.domain.VerificationLevel;
import java.util.Objects;
import java.util.UUID;

public class PaymentAccountVerificationAdapter implements AccountVerificationPort {

  private final AccountRepository accounts;

  public PaymentAccountVerificationAdapter(AccountRepository accounts) {
    this.accounts = Objects.requireNonNull(accounts);
  }

  @Override
  public VerificationLevel verificationLevel(String accountId) {
    var account = accounts.findById(UUID.fromString(accountId))
        .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountId));
    return VerificationLevel.valueOf(account.getVerificationLevel().name());
  }
}
