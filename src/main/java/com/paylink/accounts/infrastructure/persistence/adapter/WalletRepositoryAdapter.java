package com.paylink.accounts.infrastructure.persistence.adapter;

import com.paylink.accounts.application.ports.WalletRepository;
import com.paylink.accounts.domain.BalanceBucket;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.infrastructure.persistence.entity.LedgerEntryEntity;
import com.paylink.accounts.infrastructure.persistence.entity.WalletEntity;
import com.paylink.accounts.infrastructure.persistence.repository.SpringDataLedgerRepository;
import com.paylink.accounts.infrastructure.persistence.repository.SpringDataWalletRepository;
import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class WalletRepositoryAdapter implements WalletRepository {

  private final SpringDataWalletRepository wallets;
  private final SpringDataLedgerRepository ledger;

  public WalletRepositoryAdapter(SpringDataWalletRepository wallets, SpringDataLedgerRepository ledger) {
    this.wallets = wallets;
    this.ledger = ledger;
  }

  @Override
  @Transactional
  public void save(Wallet wallet) {
    if (!wallets.existsById(wallet.getId())) {
      wallets.save(
          new WalletEntity(wallet.getId(), wallet.getOwnerId(), wallet.getCurrency(), Instant.now()));
    }
    for (LedgerEntry entry : wallet.getPendingEntries()) {
      ledger.save(LedgerEntryEntity.fromDomain(entry));
    }
    wallet.clearPendingEntries();
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Wallet> findByOwnerId(UUID ownerId) {
    return wallets.findByOwnerId(ownerId).map(this::toDomain);
  }

  /** MANDATORY: a row lock is meaningless without a surrounding transaction, so fail fast. */
  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public Optional<Wallet> findByOwnerIdForUpdate(UUID ownerId) {
    return wallets.findByOwnerIdForUpdate(ownerId).map(this::toDomain);
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public Optional<Wallet> findByIdForUpdate(UUID walletId) {
    return wallets.findByIdForUpdate(walletId).map(this::toDomain);
  }

  private Wallet toDomain(WalletEntity e) {
    String currency = e.getCurrency();
    return Wallet.reconstitute(
        e.getId(),
        e.getOwnerId(),
        currency,
        new Money(orZero(ledger.balanceOf(e.getId(), BalanceBucket.AVAILABLE)), currency),
        new Money(orZero(ledger.balanceOf(e.getId(), BalanceBucket.HELD)), currency));
  }

  private static BigDecimal orZero(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }
}
