package com.paylink.accounts.presentation.dto;

import com.paylink.accounts.domain.LedgerEntry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(
    UUID id,
    String type,
    String bucket,
    String direction,
    BigDecimal amount,
    String currency,
    String reference,
    String paymentReference,
    Instant createdAt) {

  public static LedgerEntryResponse from(LedgerEntry e) {
    return new LedgerEntryResponse(e.getId(), e.getType().name(), e.getBucket().name(),
        e.getDirection().name(), e.getAmount().getAmount(), e.getAmount().getCurrency(),
        e.getReference(), e.getPaymentReference(), e.getCreatedAt());
  }
}
