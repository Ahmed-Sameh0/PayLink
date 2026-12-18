package com.paylink.accounts.domain;

import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** One immutable line of the wallet ledger. Balances are sums of these, never stored values. */
public class LedgerEntry {

  private final UUID id;
  private final UUID walletId;
  private final String paymentReference;
  private final LedgerEntryType type;
  private final BalanceBucket bucket;
  private final EntryDirection direction;
  private final Money amount;
  private final String reference;
  private final Instant createdAt;

  public LedgerEntry(
      UUID walletId,
      String paymentReference,
      LedgerEntryType type,
      BalanceBucket bucket,
      EntryDirection direction,
      Money amount,
      String reference) {
    this(UUID.randomUUID(), walletId, paymentReference, type, bucket, direction, amount, reference,
        Instant.now());
  }

  private LedgerEntry(
      UUID id,
      UUID walletId,
      String paymentReference,
      LedgerEntryType type,
      BalanceBucket bucket,
      EntryDirection direction,
      Money amount,
      String reference,
      Instant createdAt) {
    this.id = Objects.requireNonNull(id);
    this.walletId = Objects.requireNonNull(walletId, "walletId cannot be null");
    this.paymentReference = paymentReference;
    this.type = Objects.requireNonNull(type, "type cannot be null");
    this.bucket = Objects.requireNonNull(bucket, "bucket cannot be null");
    this.direction = Objects.requireNonNull(direction, "direction cannot be null");
    this.amount = Objects.requireNonNull(amount, "amount cannot be null");
    this.reference = Objects.requireNonNull(reference, "reference cannot be null");
    this.createdAt = Objects.requireNonNull(createdAt);
    if (!amount.isPositive()) {
      throw new IllegalArgumentException("ledger amount must be greater than zero");
    }
    if (reference.isBlank()) {
      throw new IllegalArgumentException("ledger reference cannot be blank");
    }
  }

  public static LedgerEntry reconstitute(
      UUID id,
      UUID walletId,
      String paymentReference,
      LedgerEntryType type,
      BalanceBucket bucket,
      EntryDirection direction,
      Money amount,
      String reference,
      Instant createdAt) {
    return new LedgerEntry(id, walletId, paymentReference, type, bucket, direction, amount,
        reference, createdAt);
  }

  /** Positive for credits, negative for debits; this is what the database stores and sums. */
  public BigDecimal signedAmount() {
    return direction == EntryDirection.CREDIT ? amount.getAmount() : amount.getAmount().negate();
  }

  public UUID getId() {
    return id;
  }

  public UUID getWalletId() {
    return walletId;
  }

  public String getPaymentReference() {
    return paymentReference;
  }

  public LedgerEntryType getType() {
    return type;
  }

  public BalanceBucket getBucket() {
    return bucket;
  }

  public EntryDirection getDirection() {
    return direction;
  }

  public Money getAmount() {
    return amount;
  }

  public String getReference() {
    return reference;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
