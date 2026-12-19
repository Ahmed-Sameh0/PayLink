package com.paylink.accounts.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.accounts.application.WalletService.HoldOutcome;
import com.paylink.accounts.application.exception.WalletNotFoundException;
import com.paylink.accounts.domain.BalanceBucket;
import com.paylink.accounts.domain.FundsHold;
import com.paylink.accounts.domain.FundsHoldStatus;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.support.InMemoryAuditLog;
import com.paylink.accounts.support.InMemoryWalletStore;
import com.paylink.accounts.support.TestUnitOfWork;
import com.paylink.shared.audit.ActorType;
import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WalletServiceTest {

  private InMemoryWalletStore store;
  private InMemoryAuditLog audit;
  private WalletService service;
  private UUID customerId;

  private static Money egp(String v) {
    return new Money(new BigDecimal(v), "EGP");
  }

  @BeforeEach
  void setUp() {
    store = new InMemoryWalletStore();
    audit = new InMemoryAuditLog();
    Clock clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC);
    service = new WalletService(store, store, store, audit, new TestUnitOfWork(store), clock);
    customerId = UUID.randomUUID();
    fundWallet(customerId, "1000.00");
  }

  private void fundWallet(UUID owner, String amount) {
    Wallet w = Wallet.open(owner, "EGP");
    w.topUp(egp(amount), "TOPUP-SEED-" + owner);
    store.save(w);
  }

  private Wallet reload(UUID owner) {
    return store.findByOwnerId(owner).orElseThrow();
  }

  // ---------------- hold ----------------
  @Test
  void holdingFundsMovesTheTotalFromAvailableToHeld() {
    HoldOutcome outcome = service.holdFunds(customerId, "PAY-1", egp("352.50"));

    assertEquals(HoldOutcome.HELD, outcome);
    assertEquals(egp("647.50"), reload(customerId).getAvailable());
    assertEquals(egp("352.50"), reload(customerId).getHeld());
    assertEquals(FundsHoldStatus.ACTIVE, store.findByPaymentReference("PAY-1").orElseThrow().getStatus());
  }

  @Test
  void insufficientFundsGivesAnOutcomeNotAnExceptionAndChangesNothing() {
    int entriesBefore = store.allEntries().size();

    HoldOutcome outcome = service.holdFunds(customerId, "PAY-1", egp("1000.01"));

    assertEquals(HoldOutcome.INSUFFICIENT_FUNDS, outcome);
    assertEquals(egp("1000.00"), reload(customerId).getAvailable());
    assertEquals(entriesBefore, store.allEntries().size());
    assertTrue(store.findByPaymentReference("PAY-1").isEmpty());
  }

  @Test
  void holdingForAnAccountWithoutAWalletFails() {
    assertThrows(WalletNotFoundException.class,
        () -> service.holdFunds(UUID.randomUUID(), "PAY-1", egp("10")));
  }

  // hard case 1: the same payment request twice must reserve the money once
  @Test
  void holdingTwiceForTheSamePaymentReservesTheMoneyOnlyOnce() {
    assertEquals(HoldOutcome.HELD, service.holdFunds(customerId, "PAY-1", egp("100.00")));
    assertEquals(HoldOutcome.HELD, service.holdFunds(customerId, "PAY-1", egp("100.00")));

    assertEquals(egp("900.00"), reload(customerId).getAvailable());
    assertEquals(egp("100.00"), reload(customerId).getHeld());
    long holdEntries = store.allEntries().stream().filter(e -> e.getType() == LedgerEntryType.HOLD).count();
    assertEquals(2, holdEntries);
  }

  @Test
  void reusingAPaymentReferenceForADifferentAmountIsRejected() {
    service.holdFunds(customerId, "PAY-1", egp("100.00"));
    assertThrows(IllegalArgumentException.class,
        () -> service.holdFunds(customerId, "PAY-1", egp("250.00")));
    assertEquals(egp("100.00"), reload(customerId).getHeld());
  }

  // ---------------- release ----------------
  @Test
  void releasingAHoldReturnsTheMoneyAndIsSafeToRepeat() {
    service.holdFunds(customerId, "PAY-1", egp("352.50"));

    assertTrue(service.releaseFunds("PAY-1", egp("352.50")));
    assertTrue(service.releaseFunds("PAY-1", egp("352.50")));

    assertEquals(egp("1000.00"), reload(customerId).getAvailable());
    assertEquals(Money.zero("EGP"), reload(customerId).getHeld());
    long releases =
        store.allEntries().stream().filter(e -> e.getType() == LedgerEntryType.HOLD_RELEASE).count();
    assertEquals(2, releases);
    assertEquals(FundsHoldStatus.RELEASED, store.findByPaymentReference("PAY-1").orElseThrow().getStatus());
  }

  @Test
  void releaseReturnsFalseForUnknownPaymentOrWrongAmountAndChangesNothing() {
    service.holdFunds(customerId, "PAY-1", egp("100.00"));

    assertFalse(service.releaseFunds("NOPE", egp("100.00")));
    assertFalse(service.releaseFunds("PAY-1", egp("99.00")));

    assertEquals(egp("100.00"), reload(customerId).getHeld());
  }

  // ---------------- capture ----------------
  @Test
  void capturingSpendsTheHeldMoneyAndIsSafeToRepeat() {
    service.holdFunds(customerId, "PAY-1", egp("352.50"));

    assertTrue(service.captureFunds("PAY-1", egp("352.50")));
    assertTrue(service.captureFunds("PAY-1", egp("352.50")));

    assertEquals(egp("647.50"), reload(customerId).getAvailable());
    assertEquals(Money.zero("EGP"), reload(customerId).getHeld());
    long captures = store.allEntries().stream().filter(e -> e.getType() == LedgerEntryType.CAPTURE).count();
    assertEquals(1, captures);
  }

  @Test
  void aSettledHoldCannotBeSettledTheOtherWay() {
    service.holdFunds(customerId, "PAY-1", egp("100.00"));
    service.captureFunds("PAY-1", egp("100.00"));
    assertFalse(service.releaseFunds("PAY-1", egp("100.00")));

    service.holdFunds(customerId, "PAY-2", egp("100.00"));
    service.releaseFunds("PAY-2", egp("100.00"));
    assertFalse(service.captureFunds("PAY-2", egp("100.00")));

    assertEquals(egp("900.00"), reload(customerId).getAvailable());
    assertEquals(Money.zero("EGP"), reload(customerId).getHeld());
  }

  // ---------------- hard case 4: concurrency ----------------
  @Test
  void tenConcurrentPaymentsForAWalletThatCoversOnlyOneLetExactlyOneSucceed() throws Exception {
    UUID owner = UUID.randomUUID();
    fundWallet(owner, "150.00");
    int threads = 10;
    ExecutorService pool = Executors.newFixedThreadPool(threads);
    CountDownLatch start = new CountDownLatch(1);
    List<Future<HoldOutcome>> results = new ArrayList<>();
    for (int i = 0; i < threads; i++) {
      String ref = "RACE-" + i;
      results.add(
          pool.submit(
              () -> {
                start.await();
                return service.holdFunds(owner, ref, egp("100.00"));
              }));
    }
    start.countDown();

    long held = 0;
    long rejected = 0;
    for (Future<HoldOutcome> f : results) {
      HoldOutcome o = f.get(10, TimeUnit.SECONDS);
      if (o == HoldOutcome.HELD) {
        held++;
      } else {
        rejected++;
      }
    }
    pool.shutdown();

    assertEquals(1, held);
    assertEquals(9, rejected);
    Wallet w = reload(owner);
    assertEquals(egp("50.00"), w.getAvailable());
    assertEquals(egp("100.00"), w.getHeld());
    assertTrue(w.getAvailable().getAmount().signum() >= 0);
  }

  @Test
  void concurrentDuplicateRequestsForTheSamePaymentReserveItOnce() throws Exception {
    int threads = 12;
    ExecutorService pool = Executors.newFixedThreadPool(threads);
    CountDownLatch start = new CountDownLatch(1);
    List<Future<HoldOutcome>> results = new ArrayList<>();
    for (int i = 0; i < threads; i++) {
      results.add(
          pool.submit(
              () -> {
                start.await();
                return service.holdFunds(customerId, "DUP-1", egp("100.00"));
              }));
    }
    start.countDown();
    for (Future<HoldOutcome> f : results) {
      assertEquals(HoldOutcome.HELD, f.get(10, TimeUnit.SECONDS));
    }
    pool.shutdown();

    assertEquals(egp("900.00"), reload(customerId).getAvailable());
    assertEquals(egp("100.00"), reload(customerId).getHeld());
  }

  // ---------------- NFR-A1: every ledger entry has an audit record ----------------
  @Test
  void everyLedgerEntryCreatedByTheServiceHasExactlyOneAuditRecord() {
    int seedEntries = store.allEntries().size();
    service.holdFunds(customerId, "PAY-1", egp("100.00"));
    service.captureFunds("PAY-1", egp("100.00"));
    service.holdFunds(customerId, "PAY-2", egp("50.00"));
    service.releaseFunds("PAY-2", egp("50.00"));

    List<LedgerEntry> created = store.allEntries().subList(seedEntries, store.allEntries().size());
    assertEquals(created.size(), audit.records().size());
    for (LedgerEntry entry : created) {
      long matches =
          audit.records().stream().filter(r -> r.entityId().equals(entry.getId().toString())).count();
      assertEquals(1, matches, "audit record missing for " + entry.getType());
    }
    assertTrue(audit.records().stream().allMatch(r -> r.actorType() == ActorType.SYSTEM));
    assertTrue(audit.records().stream().allMatch(r -> r.reason().contains("PAY-")));
  }

  // ---------------- NFR-C3: held money always traces back to an active hold ----------------
  @Test
  void heldBalanceEqualsTheSumOfActiveHolds() {
    service.holdFunds(customerId, "PAY-1", egp("100.00"));
    service.holdFunds(customerId, "PAY-2", egp("60.00"));
    service.captureFunds("PAY-1", egp("100.00"));
    service.holdFunds(customerId, "PAY-3", egp("25.00"));
    service.releaseFunds("PAY-3", egp("25.00"));

    BigDecimal active = BigDecimal.ZERO;
    for (String ref : List.of("PAY-1", "PAY-2", "PAY-3")) {
      FundsHold h = store.findByPaymentReference(ref).orElseThrow();
      if (h.getStatus() == FundsHoldStatus.ACTIVE) {
        active = active.add(h.getAmount().getAmount());
      }
    }
    assertEquals(0, active.compareTo(reload(customerId).getHeld().getAmount()));
    assertEquals(
        0,
        store.allEntries().stream()
            .filter(e -> e.getBucket() == BalanceBucket.HELD)
            .map(LedgerEntry::signedAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .compareTo(active));
  }
}
