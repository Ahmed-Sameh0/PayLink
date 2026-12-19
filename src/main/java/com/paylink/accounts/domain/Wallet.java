package com.paylink.accounts.domain;

import com.paylink.shared.domain.Money;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A customer's (or agent's) wallet. Available and held balances are derived from ledger entries:
 * the repository loads them as the SUM of the stored entries, and every operation here appends
 * new entries instead of overwriting a balance. Callers must load the wallet under a write lock.
 */
public class Wallet {

  private final UUID id;
  private final UUID ownerId;
  private final String currency;
  private Money available;
  private Money held;
  private final List<LedgerEntry> pendingEntries = new ArrayList<>();

  private Wallet(UUID id, UUID ownerId, String currency, Money available, Money held) {
    this.id = Objects.requireNonNull(id);
    this.ownerId = Objects.requireNonNull(ownerId);
    this.currency = Objects.requireNonNull(currency);
    this.available = Objects.requireNonNull(available);
    this.held = Objects.requireNonNull(held);
  }

  public static Wallet open(UUID ownerId, String currency) {
    return new Wallet(UUID.randomUUID(), ownerId, currency, Money.zero(currency),
        Money.zero(currency));
  }

  /** Rebuilds a wallet whose balances were computed as the sum of its stored ledger entries. */
  public static Wallet reconstitute(
      UUID id, UUID ownerId, String currency, Money available, Money held) {
    return new Wallet(id, ownerId, currency, available, held);
  }

  public LedgerEntry topUp(Money amount, String reference) {
    requireUsable(amount);
    return append(null, LedgerEntryType.TOP_UP, BalanceBucket.AVAILABLE, EntryDirection.CREDIT,
        amount, reference);
  }

  /** Moves money from available to held and returns the hold that tracks it. */
  public FundsHold hold(String paymentReference, Money amount) {
    requireUsable(amount);
    Objects.requireNonNull(paymentReference, "paymentReference cannot be null");
    if (available.isLessThan(amount)) {
      throw new InsufficientFundsException(
          "Available " + available.getAmount() + " is less than " + amount.getAmount());
    }
    append(paymentReference, LedgerEntryType.HOLD, BalanceBucket.AVAILABLE, EntryDirection.DEBIT,
        amount, paymentReference);
    append(paymentReference, LedgerEntryType.HOLD, BalanceBucket.HELD, EntryDirection.CREDIT,
        amount, paymentReference);
    return new FundsHold(id, paymentReference, amount);
  }

  /** Returns held money to available (payment confirmed failed). */
  public void release(FundsHold hold) {
    requireOwnHold(hold);
    hold.markReleased();
    String ref = hold.getPaymentReference();
    append(ref, LedgerEntryType.HOLD_RELEASE, BalanceBucket.HELD, EntryDirection.DEBIT,
        hold.getAmount(), ref);
    append(ref, LedgerEntryType.HOLD_RELEASE, BalanceBucket.AVAILABLE, EntryDirection.CREDIT,
        hold.getAmount(), ref);
  }

  /** Turns held money into a final charge (payment completed). */
  public void capture(FundsHold hold) {
    requireOwnHold(hold);
    hold.markCaptured();
    String ref = hold.getPaymentReference();
    append(ref, LedgerEntryType.CAPTURE, BalanceBucket.HELD, EntryDirection.DEBIT,
        hold.getAmount(), ref);
  }

  /** Compensating credit for an approved refund of a completed payment. */
  public LedgerEntry creditRefund(UUID refundRequestId, String paymentReference, Money amount) {
    requireUsable(amount);
    Objects.requireNonNull(refundRequestId, "refundRequestId cannot be null");
    return append(paymentReference, LedgerEntryType.REFUND, BalanceBucket.AVAILABLE,
        EntryDirection.CREDIT, amount, "REFUND-" + refundRequestId);
  }

  public LedgerEntry creditCommission(String paymentReference, Money amount) {
    requireUsable(amount);
    Objects.requireNonNull(paymentReference, "paymentReference cannot be null");
    return append(paymentReference, LedgerEntryType.COMMISSION, BalanceBucket.AVAILABLE,
        EntryDirection.CREDIT, amount, "COMMISSION-" + paymentReference);
  }

  private LedgerEntry append(
      String paymentReference,
      LedgerEntryType type,
      BalanceBucket bucket,
      EntryDirection direction,
      Money amount,
      String reference) {
    LedgerEntry entry =
        new LedgerEntry(id, paymentReference, type, bucket, direction, amount, reference);
    apply(entry);
    pendingEntries.add(entry);
    return entry;
  }

  private void apply(LedgerEntry entry) {
    boolean credit = entry.getDirection() == EntryDirection.CREDIT;
    if (entry.getBucket() == BalanceBucket.AVAILABLE) {
      available = credit ? available.add(entry.getAmount()) : available.subtract(entry.getAmount());
    } else {
      held = credit ? held.add(entry.getAmount()) : held.subtract(entry.getAmount());
    }
  }

  private void requireUsable(Money amount) {
    Objects.requireNonNull(amount, "amount cannot be null");
    if (!amount.isPositive()) {
      throw new IllegalArgumentException("amount must be greater than zero");
    }
    if (!currency.equals(amount.getCurrency())) {
      throw new IllegalArgumentException(
          "wallet currency is " + currency + " but amount is " + amount.getCurrency());
    }
  }

  private void requireOwnHold(FundsHold hold) {
    Objects.requireNonNull(hold, "hold cannot be null");
    if (!id.equals(hold.getWalletId())) {
      throw new IllegalArgumentException("hold does not belong to this wallet");
    }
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

  public Money getAvailable() {
    return available;
  }

  public Money getHeld() {
    return held;
  }

  /** Called by the repository once the pending entries are stored, so they are not stored twice. */
  public void clearPendingEntries() {
    pendingEntries.clear();
  }

  /** Entries created since the wallet was loaded; the repository appends exactly these. */
  public List<LedgerEntry> getPendingEntries() {
    return Collections.unmodifiableList(pendingEntries);
  }
}
