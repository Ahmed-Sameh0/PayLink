package com.paylink.accounts.support;

import com.paylink.accounts.application.ports.FundsHoldRepository;
import com.paylink.accounts.application.ports.LedgerRepository;
import com.paylink.accounts.application.ports.TopUpRepository;
import com.paylink.accounts.application.ports.WalletRepository;
import com.paylink.accounts.domain.BalanceBucket;
import com.paylink.accounts.domain.FundsHold;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.domain.WalletTopUp;
import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.ReentrantLock;

/**
 * In-memory stand-in for the wallet tables. It behaves like the database: balances are always
 * computed as the SUM of stored entries, copies are returned (no shared mutable state), a unique
 * constraint guards one hold per payment, and findXForUpdate takes a row lock that is held until
 * releaseLocks() (called when the unit of work ends), like SELECT ... FOR UPDATE.
 */
public class InMemoryWalletStore
    implements WalletRepository, LedgerRepository, FundsHoldRepository, TopUpRepository {

  private record Row(UUID id, UUID ownerId, String currency) {}

  private final Map<UUID, Row> wallets = new ConcurrentHashMap<>();
  private final List<LedgerEntry> entries = new CopyOnWriteArrayList<>();
  private final Map<String, FundsHold> holds = new ConcurrentHashMap<>();
  private final List<WalletTopUp> topUps = new CopyOnWriteArrayList<>();
  private final Map<UUID, ReentrantLock> locks = new ConcurrentHashMap<>();
  private final ThreadLocal<Deque<ReentrantLock>> held = ThreadLocal.withInitial(ArrayDeque::new);

  // ---------------- WalletRepository ----------------
  @Override
  public synchronized void save(Wallet wallet) {
    wallets.putIfAbsent(wallet.getId(), new Row(wallet.getId(), wallet.getOwnerId(), wallet.getCurrency()));
    entries.addAll(wallet.getPendingEntries());
    wallet.clearPendingEntries();
  }

  @Override
  public Optional<Wallet> findByOwnerId(UUID ownerId) {
    return wallets.values().stream().filter(r -> r.ownerId().equals(ownerId)).findFirst().map(this::load);
  }

  @Override
  public Optional<Wallet> findByOwnerIdForUpdate(UUID ownerId) {
    Optional<Row> row = wallets.values().stream().filter(r -> r.ownerId().equals(ownerId)).findFirst();
    row.ifPresent(r -> lock(r.id()));
    return row.map(this::load);
  }

  @Override
  public Optional<Wallet> findByIdForUpdate(UUID walletId) {
    Row row = wallets.get(walletId);
    if (row == null) {
      return Optional.empty();
    }
    lock(walletId);
    return Optional.of(load(row));
  }

  private void lock(UUID walletId) {
    ReentrantLock lock = locks.computeIfAbsent(walletId, id -> new ReentrantLock());
    lock.lock();
    held.get().push(lock);
  }

  public void releaseLocks() {
    Deque<ReentrantLock> mine = held.get();
    while (!mine.isEmpty()) {
      mine.pop().unlock();
    }
  }

  /** Simulated database round-trip so that unlocked read-then-write races are actually visible. */
  private static final long READ_LATENCY_MILLIS = 5;

  private Wallet load(Row row) {
    BigDecimal a = sum(row.id(), BalanceBucket.AVAILABLE);
    BigDecimal h = sum(row.id(), BalanceBucket.HELD);
    try {
      Thread.sleep(READ_LATENCY_MILLIS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    return Wallet.reconstitute(row.id(), row.ownerId(), row.currency(),
        new Money(a, row.currency()), new Money(h, row.currency()));
  }

  private BigDecimal sum(UUID walletId, BalanceBucket bucket) {
    return entries.stream()
        .filter(e -> e.getWalletId().equals(walletId) && e.getBucket() == bucket)
        .map(LedgerEntry::signedAmount)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  // ---------------- LedgerRepository ----------------
  @Override
  public List<LedgerEntry> findHistory(UUID walletId, int limit, int offset) {
    List<LedgerEntry> mine = new ArrayList<>();
    for (LedgerEntry e : entries) {
      if (e.getWalletId().equals(walletId)) {
        mine.add(e);
      }
    }
    Collections.reverse(mine);
    int from = Math.min(offset, mine.size());
    return new ArrayList<>(mine.subList(from, Math.min(from + limit, mine.size())));
  }

  @Override
  public boolean existsByWalletIdAndReference(UUID walletId, String reference) {
    return entries.stream()
        .anyMatch(e -> e.getWalletId().equals(walletId) && e.getReference().equals(reference));
  }

  @Override
  public BigDecimal sumAmountByTypeAndPaymentReference(LedgerEntryType type, String paymentReference) {
    return entries.stream()
        .filter(e -> e.getType() == type && paymentReference.equals(e.getPaymentReference()))
        .map(e -> e.getAmount().getAmount())
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  // ---------------- FundsHoldRepository ----------------
  @Override
  public synchronized void save(FundsHold hold) {
    FundsHold existing = holds.get(hold.getPaymentReference());
    if (existing != null && !existing.getId().equals(hold.getId())) {
      throw new IllegalStateException("unique constraint violated: one hold per payment");
    }
    holds.put(hold.getPaymentReference(), copy(hold));
  }

  @Override
  public Optional<FundsHold> findByPaymentReference(String paymentReference) {
    return Optional.ofNullable(holds.get(paymentReference)).map(InMemoryWalletStore::copy);
  }

  private static FundsHold copy(FundsHold h) {
    return FundsHold.reconstitute(h.getId(), h.getWalletId(), h.getPaymentReference(), h.getAmount(),
        h.getStatus(), h.getCreatedAt());
  }

  // ---------------- TopUpRepository ----------------
  @Override
  public void save(WalletTopUp topUp) {
    topUps.add(topUp);
  }

  // ---------------- test helpers ----------------
  public List<LedgerEntry> allEntries() {
    return List.copyOf(entries);
  }

  public List<WalletTopUp> topUps() {
    return List.copyOf(topUps);
  }

  public int walletCount() {
    return wallets.size();
  }
}
