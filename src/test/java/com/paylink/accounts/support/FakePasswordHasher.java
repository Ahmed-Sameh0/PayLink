package com.paylink.accounts.support;

import com.paylink.accounts.application.ports.PasswordHasher;

public class FakePasswordHasher implements PasswordHasher {

  @Override
  public String hash(String rawPassword) {
    return "hashed:" + rawPassword;
  }

  @Override
  public boolean matches(String rawPassword, String hash) {
    return hash(rawPassword).equals(hash);
  }
}
