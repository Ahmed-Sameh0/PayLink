package com.paylink.accounts.application;

import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.application.ports.PasswordHasher;
import com.paylink.accounts.domain.AccountHolder;
import java.util.Objects;

/** Log in by phone and password. Failures are deliberately indistinguishable. */
public class AuthenticateAccount {

  private static final String GENERIC = "Invalid phone number or password";

  private final AccountRepository accounts;
  private final PasswordHasher hasher;

  public AuthenticateAccount(AccountRepository accounts, PasswordHasher hasher) {
    this.accounts = Objects.requireNonNull(accounts);
    this.hasher = Objects.requireNonNull(hasher);
  }

  public AccountHolder execute(String phone, String rawPassword) {
    String normalised;
    try {
      normalised = AccountHolder.normalisePhone(phone);
    } catch (IllegalArgumentException e) {
      throw new NotAuthorizedException(GENERIC);
    }
    AccountHolder account =
        accounts.findByPhone(normalised).orElseThrow(() -> new NotAuthorizedException(GENERIC));
    if (rawPassword == null || !hasher.matches(rawPassword, account.getPasswordHash())) {
      throw new NotAuthorizedException(GENERIC);
    }
    return account;
  }
}
