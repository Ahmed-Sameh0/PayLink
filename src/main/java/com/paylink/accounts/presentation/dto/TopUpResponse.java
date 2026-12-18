package com.paylink.accounts.presentation.dto;

import com.paylink.accounts.domain.WalletTopUp;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TopUpResponse(
    UUID id,
    String status,
    String method,
    BigDecimal amount,
    String currency,
    UUID agentId,
    String failureReason,
    Instant createdAt) {

  public static TopUpResponse from(WalletTopUp t) {
    return new TopUpResponse(t.getId(), t.getStatus().name(), t.getMethod().name(),
        t.getAmount().getAmount(), t.getAmount().getCurrency(), t.getAgentId(), t.getFailureReason(),
        t.getCreatedAt());
  }
}
