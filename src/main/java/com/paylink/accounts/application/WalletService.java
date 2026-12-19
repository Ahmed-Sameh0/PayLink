package com.paylink.accounts.application;

import com.paylink.accounts.application.exception.WalletNotFoundException;
import com.paylink.accounts.application.ports.FundsHoldRepository;
import com.paylink.accounts.application.ports.LedgerRepository;
import com.paylink.accounts.application.ports.UnitOfWork;
import com.paylink.accounts.application.ports.WalletRepository;
import com.paylink.accounts.domain.FundsHold;
import com.paylink.accounts.domain.FundsHoldStatus;
import com.paylink.accounts.domain.InsufficientFundsException;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.Wallet;
import com.paylink.shared.audit.AuditLogPort;
import com.paylink.shared.domain.Money;
import com.paylink.accounts.domain.LedgerEntryType;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Money operations that Payment Processing (and later Fees) call. Every method runs in one
 * transaction, takes the wallet row lock FIRST, then re-reads the hold under that lock; this is
 * what makes duplicate and concurrent requests safe. Every method is idempotent per payment.
 */
public class WalletService {

  public enum HoldOutcome {
    HELD,
    INSUFFICIENT_FUNDS
  }

  private final WalletRepository wallets;
  private final FundsHoldRepository holds;
  private final LedgerRepository ledger;
  private final UnitOfWork unitOfWork;
  private final LedgerAuditor auditor;

  public WalletService(
      WalletRepository wallets,
      FundsHoldRepository holds,
      LedgerRepository ledger,
      AuditLogPort audit,
      UnitOfWork unitOfWork,
      Clock clock) {
    this.wallets = Objects.requireNonNull(wallets);
    this.holds = Objects.requireNonNull(holds);
    this.ledger = Objects.requireNonNull(ledger);
    this.unitOfWork = Objects.requireNonNull(unitOfWork);
    this.auditor = new LedgerAuditor(Objects.requireNonNull(audit), Objects.requireNonNull(clock));
  }

  /** FR-12: reserve the payment total before calling the biller. */
  public HoldOutcome holdFunds(UUID customerId, String paymentReference, Money amount) {
    requireReference(paymentReference);
    Objects.requireNonNull(amount, "amount cannot be null");
    return unitOfWork.execute(
        () -> {
          Wallet wallet =
              wallets
                  .findByOwnerIdForUpdate(customerId)
                  .orElseThrow(() -> new WalletNotFoundException("No wallet for " + customerId));

          Optional<FundsHold> existing = holds.findByPaymentReference(paymentReference);
          if (existing.isPresent()) {
            return replayHold(existing.get(), wallet, amount);
          }
          try {
            FundsHold hold = wallet.hold(paymentReference, amount);
            persist(wallet, hold, "Hold funds for payment " + paymentReference);
            return HoldOutcome.HELD;
          } catch (InsufficientFundsException e) {
            return HoldOutcome.INSUFFICIENT_FUNDS;
          }
        });
  }

  /** Failed payment: return the held money to the wallet. True if the funds are available again. */
  public boolean releaseFunds(String paymentReference, Money amount) {
    return settle(paymentReference, amount, FundsHoldStatus.RELEASED);
  }

  /** Completed payment: turn the hold into a final charge. */
  public boolean captureFunds(String paymentReference, Money amount) {
    return settle(paymentReference, amount, FundsHoldStatus.CAPTURED);
  }

  private boolean settle(String paymentReference, Money amount, FundsHoldStatus target) {
    requireReference(paymentReference);
    Objects.requireNonNull(amount, "amount cannot be null");
    return unitOfWork.execute(
        () -> {
          Optional<FundsHold> unlocked = holds.findByPaymentReference(paymentReference);
          if (unlocked.isEmpty()) {
            return false;
          }
          Wallet wallet =
              wallets
                  .findByIdForUpdate(unlocked.get().getWalletId())
                  .orElseThrow(() -> new WalletNotFoundException("Wallet of hold is missing"));
          FundsHold hold = holds.findByPaymentReference(paymentReference).orElseThrow();

          if (!hold.getAmount().equals(amount)) {
            return false;
          }
          if (hold.getStatus() == target) {
            return true;
          }
          if (hold.getStatus() != FundsHoldStatus.ACTIVE) {
            return false;
          }
          if (target == FundsHoldStatus.RELEASED) {
            wallet.release(hold);
            persist(wallet, hold, "Release held funds of failed payment " + paymentReference);
          } else {
            wallet.capture(hold);
            persist(wallet, hold, "Capture held funds of completed payment " + paymentReference);
          }
          return true;
        });
  }

  /**
   * FR-27: compensating credit for an approved refund of a COMPLETED payment. Safe to repeat for
   * the same refund request, and the total refunded can never exceed the payment's held amount.
   */
  public boolean creditRefund(UUID refundRequestId, String paymentReference, Money amount) {
    Objects.requireNonNull(refundRequestId, "refundRequestId cannot be null");
    requireReference(paymentReference);
    Objects.requireNonNull(amount, "amount cannot be null");
    return unitOfWork.execute(
        () -> {
          Optional<FundsHold> unlocked = holds.findByPaymentReference(paymentReference);
          if (unlocked.isEmpty()) {
            return false;
          }
          Wallet wallet =
              wallets
                  .findByIdForUpdate(unlocked.get().getWalletId())
                  .orElseThrow(() -> new WalletNotFoundException("Wallet of hold is missing"));
          FundsHold hold = holds.findByPaymentReference(paymentReference).orElseThrow();

          if (hold.getStatus() != FundsHoldStatus.CAPTURED) {
            return false;
          }
          if (ledger.existsByWalletIdAndReference(wallet.getId(), "REFUND-" + refundRequestId)) {
            return true;
          }
          BigDecimal alreadyRefunded =
              ledger.sumAmountByTypeAndPaymentReference(LedgerEntryType.REFUND, paymentReference);
          if (alreadyRefunded.add(amount.getAmount()).compareTo(hold.getAmount().getAmount()) > 0) {
            return false;
          }
          wallet.creditRefund(refundRequestId, paymentReference, amount);
          persistEntries(wallet, "Refund of completed payment " + paymentReference);
          return true;
        });
  }

  /** FR-17: the agent's share of the fee, credited when the payment completes. Once per payment. */
  public boolean creditCommission(UUID agentId, String paymentReference, Money amount) {
    requireReference(paymentReference);
    Objects.requireNonNull(amount, "amount cannot be null");
    return unitOfWork.execute(
        () -> {
          Wallet wallet =
              wallets
                  .findByOwnerIdForUpdate(agentId)
                  .orElseThrow(() -> new WalletNotFoundException("No wallet for agent " + agentId));
          if (ledger.existsByWalletIdAndReference(wallet.getId(), "COMMISSION-" + paymentReference)) {
            return true;
          }
          wallet.creditCommission(paymentReference, amount);
          persistEntries(wallet, "Agent commission for completed payment " + paymentReference);
          return true;
        });
  }

  private void persistEntries(Wallet wallet, String reason) {
    List<LedgerEntry> entries = List.copyOf(wallet.getPendingEntries());
    wallets.save(wallet);
    auditor.system(entries, reason);
  }

  private HoldOutcome replayHold(FundsHold existing, Wallet wallet, Money amount) {
    if (!existing.getWalletId().equals(wallet.getId()) || !existing.getAmount().equals(amount)) {
      throw new IllegalArgumentException(
          "Payment reference " + existing.getPaymentReference() + " was already used differently");
    }
    if (existing.getStatus() != FundsHoldStatus.ACTIVE) {
      throw new IllegalStateException(
          "Hold for " + existing.getPaymentReference() + " is already " + existing.getStatus());
    }
    return HoldOutcome.HELD;
  }

  private void persist(Wallet wallet, FundsHold hold, String reason) {
    List<LedgerEntry> entries = List.copyOf(wallet.getPendingEntries());
    wallets.save(wallet);
    holds.save(hold);
    auditor.system(entries, reason);
  }

  private static void requireReference(String paymentReference) {
    if (paymentReference == null || paymentReference.isBlank()) {
      throw new IllegalArgumentException("paymentReference cannot be blank");
    }
  }
}
