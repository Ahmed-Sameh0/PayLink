package com.paylink.shared.security;

import com.paylink.accounts.domain.AccountRole;
import java.util.Objects;
import java.util.UUID;

public record AuthenticatedCaller(UUID accountId, AccountRole role) {

  public AuthenticatedCaller {
    Objects.requireNonNull(accountId);
    Objects.requireNonNull(role);
  }

  public boolean hasRole(AccountRole expected) {
    return role == expected;
  }

  public boolean isStaff() {
    return role == AccountRole.SUPPORT || role == AccountRole.ADMIN;
  }
}
