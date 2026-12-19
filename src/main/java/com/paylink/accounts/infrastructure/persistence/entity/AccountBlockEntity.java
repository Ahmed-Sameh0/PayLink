package com.paylink.accounts.infrastructure.persistence.entity;

import com.paylink.accounts.domain.AccountBlock;
import com.paylink.accounts.domain.BlockSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account_blocks")
public class AccountBlockEntity {

  @Id
  @Column(name = "block_id", nullable = false)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private AccountEntity account;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private BlockSource source;

  @Column(nullable = false, length = 500)
  private String reason;

  @Column(name = "blocked_at", nullable = false)
  private Instant blockedAt;

  @Column(name = "blocked_until")
  private Instant blockedUntil;

  @Column(name = "lifted_at")
  private Instant liftedAt;

  protected AccountBlockEntity() {}

  static AccountBlockEntity fromDomain(AccountBlock block, AccountEntity account) {
    AccountBlockEntity e = new AccountBlockEntity();
    e.id = block.getId();
    e.account = account;
    e.source = block.getSource();
    e.reason = block.getReason();
    e.blockedAt = block.getBlockedAt();
    e.blockedUntil = block.getBlockedUntil();
    e.liftedAt = block.getLiftedAt();
    return e;
  }

  UUID getId() {
    return id;
  }

  void syncFrom(AccountBlock block) {
    this.liftedAt = block.getLiftedAt();
  }

  AccountBlock toDomain() {
    return AccountBlock.reconstitute(id, source, reason, blockedAt, blockedUntil, liftedAt);
  }
}
