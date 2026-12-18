package com.paylink.accounts.application;

import com.paylink.accounts.application.exception.AccountNotFoundException;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.application.exception.WalletNotFoundException;
import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.application.ports.LedgerRepository;
import com.paylink.accounts.application.ports.WalletRepository;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.AccountRole;
import com.paylink.accounts.domain.Wallet;
import java.util.Objects;
import java.util.UUID;

/** US-3: own balances and history; support and admin may look at any wallet. Works when blocked. */
public class GetWalletOverview {

  private static final int MAX_PAGE_SIZE = 100;

  private final AccountRepository accounts;
  private final WalletRepository wallets;
  private final LedgerRepository ledger;

  public GetWalletOverview(
      AccountRepository accounts, WalletRepository wallets, LedgerRepository ledger) {
    this.accounts = Objects.requireNonNull(accounts);
    this.wallets = Objects.requireNonNull(wallets);
    this.ledger = Objects.requireNonNull(ledger);
  }

  public WalletOverview execute(UUID requesterId, UUID ownerId, int limit, int offset) {
    if (limit < 1 || limit > MAX_PAGE_SIZE || offset < 0) {
      throw new IllegalArgumentException(
          "limit must be 1.." + MAX_PAGE_SIZE + " and offset must not be negative");
    }
    AccountHolder requester =
        accounts.findById(requesterId).orElseThrow(() -> new AccountNotFoundException("Unknown requester"));
    boolean staff = requester.getRole() == AccountRole.SUPPORT || requester.getRole() == AccountRole.ADMIN;
    if (!staff && !requesterId.equals(ownerId)) {
      throw new NotAuthorizedException("You can only view your own wallet");
    }
    Wallet wallet =
        wallets.findByOwnerId(ownerId).orElseThrow(() -> new WalletNotFoundException("No wallet for " + ownerId));
    return new WalletOverview(
        ownerId,
        wallet.getCurrency(),
        wallet.getAvailable(),
        wallet.getHeld(),
        ledger.findHistory(wallet.getId(), limit, offset));
  }
}
