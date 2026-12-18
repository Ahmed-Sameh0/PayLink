package com.paylink.accounts.infrastructure.persistence.entity;

import com.paylink.accounts.domain.TopUpMethod;
import com.paylink.accounts.domain.TopUpStatus;
import com.paylink.accounts.domain.WalletTopUp;
import com.paylink.shared.domain.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "wallet_top_ups")
public class WalletTopUpEntity {

  @Id
  @Column(name = "top_up_id", nullable = false)
  private UUID id;

  @Column(name = "wallet_id", nullable = false)
  private UUID walletId;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal amount;

  @Column(nullable = false, length = 3)
  private String currency;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private TopUpMethod method;

  @Column(name = "agent_id")
  private UUID agentId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private TopUpStatus status;

  @Column(name = "failure_reason", length = 255)
  private String failureReason;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected WalletTopUpEntity() {}

  public static WalletTopUpEntity fromDomain(WalletTopUp t) {
    WalletTopUpEntity e = new WalletTopUpEntity();
    e.id = t.getId();
    e.walletId = t.getWalletId();
    e.amount = t.getAmount().getAmount();
    e.currency = t.getAmount().getCurrency();
    e.method = t.getMethod();
    e.agentId = t.getAgentId();
    e.status = t.getStatus();
    e.failureReason = t.getFailureReason();
    e.createdAt = t.getCreatedAt();
    return e;
  }

  public WalletTopUp toDomain() {
    return WalletTopUp.reconstitute(id, walletId, new Money(amount, currency), method, agentId, status,
        failureReason, createdAt);
  }
}
