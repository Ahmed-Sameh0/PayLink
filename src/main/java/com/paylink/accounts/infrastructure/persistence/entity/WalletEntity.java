package com.paylink.accounts.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Identity row only. Balances are never stored here: they are SUMs over ledger_entries. */
@Entity
@Table(name = "wallets")
public class WalletEntity {

  @Id
  @Column(name = "wallet_id", nullable = false)
  private UUID id;

  @Column(name = "user_id", nullable = false, unique = true)
  private UUID ownerId;

  @Column(nullable = false, length = 3)
  private String currency;

  @Column(nullable = false, length = 20)
  private String status;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected WalletEntity() {}

  public WalletEntity(UUID id, UUID ownerId, String currency, Instant createdAt) {
    this.id = id;
    this.ownerId = ownerId;
    this.currency = currency;
    this.status = "ACTIVE";
    this.createdAt = createdAt;
  }

  public UUID getId() {
    return id;
  }

  public UUID getOwnerId() {
    return ownerId;
  }

  public String getCurrency() {
    return currency;
  }
}
