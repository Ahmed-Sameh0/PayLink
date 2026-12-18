package com.paylink.accounts.infrastructure.persistence.entity;

import com.paylink.accounts.domain.BalanceBucket;
import com.paylink.accounts.domain.EntryDirection;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.shared.domain.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** Append-only. The identity column "seq" gives a stable newest-first order. */
@Entity
@Immutable
@Table(name = "ledger_entries")
public class LedgerEntryEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "seq")
  private Long seq;

  @Column(name = "entry_id", nullable = false, unique = true, updatable = false)
  private UUID entryId;

  @Column(name = "wallet_id", nullable = false, updatable = false)
  private UUID walletId;

  @Column(name = "payment_reference", length = 100, updatable = false)
  private String paymentReference;

  @Enumerated(EnumType.STRING)
  @Column(name = "entry_type", nullable = false, length = 30, updatable = false)
  private LedgerEntryType type;

  @Enumerated(EnumType.STRING)
  @Column(name = "balance_bucket", nullable = false, length = 20, updatable = false)
  private BalanceBucket bucket;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 10, updatable = false)
  private EntryDirection direction;

  @Column(nullable = false, precision = 19, scale = 4, updatable = false)
  private BigDecimal amount;

  @Column(nullable = false, length = 3, updatable = false)
  private String currency;

  @Column(nullable = false, length = 100, updatable = false)
  private String reference;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected LedgerEntryEntity() {}

  public static LedgerEntryEntity fromDomain(LedgerEntry entry) {
    LedgerEntryEntity e = new LedgerEntryEntity();
    e.entryId = entry.getId();
    e.walletId = entry.getWalletId();
    e.paymentReference = entry.getPaymentReference();
    e.type = entry.getType();
    e.bucket = entry.getBucket();
    e.direction = entry.getDirection();
    e.amount = entry.getAmount().getAmount();
    e.currency = entry.getAmount().getCurrency();
    e.reference = entry.getReference();
    e.createdAt = entry.getCreatedAt();
    return e;
  }

  public LedgerEntry toDomain() {
    return LedgerEntry.reconstitute(entryId, walletId, paymentReference, type, bucket, direction,
        new Money(amount, currency), reference, createdAt);
  }
}
