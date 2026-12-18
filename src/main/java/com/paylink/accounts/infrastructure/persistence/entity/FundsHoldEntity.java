package com.paylink.accounts.infrastructure.persistence.entity;

import com.paylink.accounts.domain.FundsHold;
import com.paylink.accounts.domain.FundsHoldStatus;
import com.paylink.shared.domain.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "funds_holds",
    uniqueConstraints =
        @UniqueConstraint(name = "uk_funds_holds_payment_reference", columnNames = "payment_reference"))
public class FundsHoldEntity {

  @Id
  @Column(name = "hold_id", nullable = false)
  private UUID id;

  @Column(name = "wallet_id", nullable = false)
  private UUID walletId;

  @Column(name = "payment_reference", nullable = false, length = 100)
  private String paymentReference;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal amount;

  @Column(nullable = false, length = 3)
  private String currency;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private FundsHoldStatus status;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected FundsHoldEntity() {}

  public static FundsHoldEntity fromDomain(FundsHold hold) {
    FundsHoldEntity e = new FundsHoldEntity();
    e.id = hold.getId();
    e.walletId = hold.getWalletId();
    e.paymentReference = hold.getPaymentReference();
    e.amount = hold.getAmount().getAmount();
    e.currency = hold.getAmount().getCurrency();
    e.createdAt = hold.getCreatedAt();
    e.status = hold.getStatus();
    return e;
  }

  /** Only the status ever changes. */
  public void updateFromDomain(FundsHold hold) {
    this.status = hold.getStatus();
  }

  public FundsHold toDomain() {
    return FundsHold.reconstitute(id, walletId, paymentReference, new Money(amount, currency), status,
        createdAt);
  }
}
