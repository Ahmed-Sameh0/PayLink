package com.paylink.accounts.application.ports;

import com.paylink.accounts.domain.Wallet;
import java.util.Optional;
import java.util.UUID;

/**
 * Loads wallets with balances computed as the SUM of ledger entries. The ForUpdate variants take a
 * pessimistic write lock held until the surrounding transaction ends; every operation that
 * changes money must use them. {@code save} inserts the wallet if new and appends its pending
 * ledger entries; it never rewrites a balance.
 */
public interface WalletRepository {

  void save(Wallet wallet);

  Optional<Wallet> findByOwnerId(UUID ownerId);

  Optional<Wallet> findByOwnerIdForUpdate(UUID ownerId);

  Optional<Wallet> findByIdForUpdate(UUID walletId);
}
