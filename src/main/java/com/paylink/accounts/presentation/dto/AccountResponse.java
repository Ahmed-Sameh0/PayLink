package com.paylink.accounts.presentation.dto;

import com.paylink.accounts.domain.AccountHolder;
import java.time.Instant;
import java.util.UUID;

/** Never includes the password hash. */
public record AccountResponse(
    UUID id,
    String fullName,
    String phone,
    String email,
    String role,
    String verificationLevel,
    String terminalId,
    boolean blocked,
    Instant createdAt) {

  public static AccountResponse from(AccountHolder a, Instant now) {
    return new AccountResponse(a.getId(), a.getFullName(), a.getPhone(), a.getEmail(),
        a.getRole().name(), a.getVerificationLevel().name(), a.getTerminalId(), a.isBlocked(now),
        a.getCreatedAt());
  }
}
