package com.paylink.accounts.domain;

import com.paylink.shared.domain.Money;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Money reserved for one payment. A hold is settled exactly once: released or captured. */
public class FundsHold {

  private final UUID id;
  private final UUID walletId;
  private final String paymentReference;
  private final Money amount;
  private FundsHoldStatus status;
  private final Instant createdAt;

  FundsHold(UUID walletId, String paymentReference, Money amount) {
    this(UUID.randomUUID(), walletId, paymentReference, amount, FundsHoldStatus.ACTIVE,
        Instant.now());
  }

  private FundsHold(
      UUID id,
      UUID walletId,
      String paymentReference,
      Money amount,
      FundsHoldStatus status,
      Instant createdAt) {
    this.id = Objects.requireNonNull(id);
    this.walletId = Objects.requireNonNull(walletId);
    this.paymentReference = Objects.requireNonNull(paymentReference);
    this.amount = Objects.requireNonNull(amount);
    this.status = Objects.requireNonNull(status);
    this.createdAt = Objects.requireNonNull(createdAt);
  }

  public static FundsHold reconstitute(
      UUID id,
      UUID walletId,
      String paymentReference,
      Money amount,
      FundsHoldStatus status,
      Instant createdAt) {
    return new FundsHold(id, walletId, paymentReference, amount, status, createdAt);
  }

  void markReleased() {
    requireActive("release");
    this.status = FundsHoldStatus.RELEASED;
  }

  void markCaptured() {
    requireActive("capture");
    this.status = FundsHoldStatus.CAPTURED;
  }

  private void requireActive(String action) {
    if (status != FundsHoldStatus.ACTIVE) {
      throw new IllegalStateException("Cannot " + action + " a hold that is " + status);
    }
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

  public Money getAmount() {
    return amount;
  }

  public FundsHoldStatus getStatus() {
    return status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
