package com.paylink.accounts.application;

import com.paylink.accounts.application.exception.AccountNotFoundException;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.application.exception.WalletNotFoundException;
import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.application.ports.CardGatewayPort;
import com.paylink.accounts.application.ports.CardGatewayPort.CardAuthorization;
import com.paylink.accounts.application.ports.TopUpRepository;
import com.paylink.accounts.application.ports.UnitOfWork;
import com.paylink.accounts.application.ports.WalletRepository;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.AccountRole;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.domain.WalletTopUp;
import com.paylink.shared.domain.Money;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** US-4: add money by simulated card (customer) or by cash handed to an agent. */
public class TopUpWallet {

  private final AccountRepository accounts;
  private final WalletRepository wallets;
  private final TopUpRepository topUps;
  private final CardGatewayPort cardGateway;
  private final UnitOfWork unitOfWork;
  private final LedgerAuditor auditor;

  public TopUpWallet(
      AccountRepository accounts,
      WalletRepository wallets,
      TopUpRepository topUps,
      CardGatewayPort cardGateway,
      com.paylink.shared.audit.AuditLogPort audit,
      UnitOfWork unitOfWork,
      Clock clock) {
    this.accounts = Objects.requireNonNull(accounts);
    this.wallets = Objects.requireNonNull(wallets);
    this.topUps = Objects.requireNonNull(topUps);
    this.cardGateway = Objects.requireNonNull(cardGateway);
    this.unitOfWork = Objects.requireNonNull(unitOfWork);
    this.auditor = new LedgerAuditor(Objects.requireNonNull(audit), Objects.requireNonNull(clock));
  }

  /** Returns the top-up; its status is FAILED (with a reason) when the card is declined. */
  public WalletTopUp byCard(UUID customerId, Money amount, String cardToken) {
    requirePositive(amount);
    AccountHolder customer = find(customerId, "Customer");
    if (customer.getRole() != AccountRole.CUSTOMER) {
      throw new NotAuthorizedException("Only customers can top up by card");
    }
    // The external call happens outside the transaction so no row lock is held while waiting.
    CardAuthorization authorization = cardGateway.authorize(cardToken, amount);
    return unitOfWork.execute(
        () -> {
          Wallet wallet = lockWalletOf(customerId);
          WalletTopUp topUp = WalletTopUp.card(wallet.getId(), amount);
          if (!authorization.approved()) {
            topUp.markFailed(authorization.declineReason());
            topUps.save(topUp);
            return topUp;
          }
          credit(wallet, topUp, customerId.toString(), "Wallet top-up by simulated card");
          return topUp;
        });
  }

  public WalletTopUp byAgentCash(UUID agentId, UUID customerId, Money amount) {
    requirePositive(amount);
    AccountHolder agent = find(agentId, "Agent");
    if (agent.getRole() != AccountRole.AGENT) {
      throw new NotAuthorizedException("Only agents can take cash top-ups");
    }
    AccountHolder customer = find(customerId, "Customer");
    if (customer.getRole() != AccountRole.CUSTOMER) {
      throw new AccountNotFoundException("No customer with that id");
    }
    return unitOfWork.execute(
        () -> {
          Wallet wallet = lockWalletOf(customerId);
          WalletTopUp topUp = WalletTopUp.agentCash(wallet.getId(), amount, agentId);
          credit(wallet, topUp, agentId.toString(), "Cash top-up taken by agent " + agent.getTerminalId());
          return topUp;
        });
  }

  private void credit(Wallet wallet, WalletTopUp topUp, String actorId, String reason) {
    wallet.topUp(topUp.getAmount(), topUp.ledgerReference());
    List<LedgerEntry> entries = List.copyOf(wallet.getPendingEntries());
    wallets.save(wallet);
    topUp.markSucceeded();
    topUps.save(topUp);
    auditor.user(entries, actorId, reason);
  }

  private Wallet lockWalletOf(UUID ownerId) {
    return wallets
        .findByOwnerIdForUpdate(ownerId)
        .orElseThrow(() -> new WalletNotFoundException("No wallet for " + ownerId));
  }

  private AccountHolder find(UUID id, String what) {
    return accounts.findById(id).orElseThrow(() -> new AccountNotFoundException(what + " not found"));
  }

  private static void requirePositive(Money amount) {
    Objects.requireNonNull(amount, "amount cannot be null");
    if (!amount.isPositive()) {
      throw new IllegalArgumentException("top-up amount must be greater than zero");
    }
  }
}
