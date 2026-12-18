package com.paylink.accounts.domain;

import com.paylink.shared.domain.Money;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** A request to add money to a wallet, by simulated card or by cash handed to an agent. */
public class WalletTopUp {

  private final UUID id;
  private final UUID walletId;
  private final Money amount;
  private final TopUpMethod method;
  private final UUID agentId;
  private TopUpStatus status;
  private String failureReason;
  private final Instant createdAt;

  private WalletTopUp(
      UUID id,
      UUID walletId,
      Money amount,
      TopUpMethod method,
      UUID agentId,
      TopUpStatus status,
      String failureReason,
      Instant createdAt) {
    this.id = Objects.requireNonNull(id);
    this.walletId = Objects.requireNonNull(walletId, "walletId cannot be null");
    this.amount = Objects.requireNonNull(amount, "amount cannot be null");
    this.method = Objects.requireNonNull(method);
    this.agentId = agentId;
    this.status = Objects.requireNonNull(status);
    this.failureReason = failureReason;
    this.createdAt = Objects.requireNonNull(createdAt);
    if (!amount.isPositive()) {
      throw new IllegalArgumentException("top-up amount must be greater than zero");
    }
    if (method == TopUpMethod.AGENT_CASH && agentId == null) {
      throw new IllegalArgumentException("a cash top-up must be linked to an agent");
    }
  }

  public static WalletTopUp card(UUID walletId, Money amount) {
    return new WalletTopUp(UUID.randomUUID(), walletId, amount, TopUpMethod.SIMULATED_CARD, null,
        TopUpStatus.PENDING, null, Instant.now());
  }

  public static WalletTopUp agentCash(UUID walletId, Money amount, UUID agentId) {
    return new WalletTopUp(UUID.randomUUID(), walletId, amount, TopUpMethod.AGENT_CASH, agentId,
        TopUpStatus.PENDING, null, Instant.now());
  }

  public static WalletTopUp reconstitute(
      UUID id,
      UUID walletId,
      Money amount,
      TopUpMethod method,
      UUID agentId,
      TopUpStatus status,
      String failureReason,
      Instant createdAt) {
    return new WalletTopUp(id, walletId, amount, method, agentId, status, failureReason, createdAt);
  }

  public void markSucceeded() {
    requirePending();
    this.status = TopUpStatus.SUCCEEDED;
  }

  public void markFailed(String reason) {
    requirePending();
    this.status = TopUpStatus.FAILED;
    this.failureReason = reason;
  }

  private void requirePending() {
    if (status != TopUpStatus.PENDING) {
      throw new IllegalStateException("Top-up is already " + status);
    }
  }

  /** The reference its ledger entry carries. */
  public String ledgerReference() {
    return "TOPUP-" + id;
  }

  public UUID getId() {
    return id;
  }

  public UUID getWalletId() {
    return walletId;
  }

  public Money getAmount() {
    return amount;
  }

  public TopUpMethod getMethod() {
    return method;
  }

  public UUID getAgentId() {
    return agentId;
  }

  public TopUpStatus getStatus() {
    return status;
  }

  public String getFailureReason() {
    return failureReason;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
