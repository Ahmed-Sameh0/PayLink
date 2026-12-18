package com.paylink.accounts.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** One entry in an account's block history. VELOCITY blocks expire; SUPPORT blocks do not. */
public class AccountBlock {

  private final UUID id;
  private final BlockSource source;
  private final String reason;
  private final Instant blockedAt;
  private final Instant blockedUntil;
  private Instant liftedAt;

  AccountBlock(BlockSource source, String reason, Instant blockedAt, Instant blockedUntil) {
    this(UUID.randomUUID(), source, reason, blockedAt, blockedUntil, null);
  }

  private AccountBlock(
      UUID id,
      BlockSource source,
      String reason,
      Instant blockedAt,
      Instant blockedUntil,
      Instant liftedAt) {
    this.id = Objects.requireNonNull(id);
    this.source = Objects.requireNonNull(source, "source cannot be null");
    this.reason = Objects.requireNonNull(reason, "reason cannot be null");
    this.blockedAt = Objects.requireNonNull(blockedAt, "blockedAt cannot be null");
    this.blockedUntil = blockedUntil;
    this.liftedAt = liftedAt;
    if (reason.isBlank()) {
      throw new IllegalArgumentException("a block needs a reason");
    }
  }

  public static AccountBlock reconstitute(
      UUID id,
      BlockSource source,
      String reason,
      Instant blockedAt,
      Instant blockedUntil,
      Instant liftedAt) {
    return new AccountBlock(id, source, reason, blockedAt, blockedUntil, liftedAt);
  }

  public boolean isActiveAt(Instant now) {
    boolean notLifted = liftedAt == null || now.isBefore(liftedAt);
    boolean notExpired = blockedUntil == null || now.isBefore(blockedUntil);
    return notLifted && notExpired;
  }

  void lift(Instant when) {
    this.liftedAt = when;
  }

  public UUID getId() {
    return id;
  }

  public BlockSource getSource() {
    return source;
  }

  public String getReason() {
    return reason;
  }

  public Instant getBlockedAt() {
    return blockedAt;
  }

  public Instant getBlockedUntil() {
    return blockedUntil;
  }

  public Instant getLiftedAt() {
    return liftedAt;
  }
}
