package com.paylink.accounts.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WalletTest {

  private Wallet wallet;

  private static Money egp(String v) {
    return new Money(new BigDecimal(v), "EGP");
  }

  @BeforeEach
  void setUp() {
    wallet = Wallet.open(UUID.randomUUID(), "EGP");
  }

  private BigDecimal sum(List<LedgerEntry> entries, BalanceBucket bucket) {
    return entries.stream()
        .filter(e -> e.getBucket() == bucket)
        .map(LedgerEntry::signedAmount)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  // ---- US-1: a new wallet starts empty ----
  @Test
  void newWalletHasZeroAvailableAndHeldAndNoEntries() {
    assertEquals(Money.zero("EGP"), wallet.getAvailable());
    assertEquals(Money.zero("EGP"), wallet.getHeld());
    assertTrue(wallet.getPendingEntries().isEmpty());
  }

  // ---- US-4: top-up ----
  @Test
  void topUpCreatesExactlyOneCreditEntryAndRaisesAvailable() {
    LedgerEntry entry = wallet.topUp(egp("500.00"), "TOPUP-1");

    assertEquals(egp("500.00"), wallet.getAvailable());
    assertEquals(1, wallet.getPendingEntries().size());
    assertEquals(LedgerEntryType.TOP_UP, entry.getType());
    assertEquals(BalanceBucket.AVAILABLE, entry.getBucket());
    assertEquals(EntryDirection.CREDIT, entry.getDirection());
    assertEquals("TOPUP-1", entry.getReference());
    assertEquals(wallet.getId(), entry.getWalletId());
  }

  @Test
  void topUpOfZeroIsRejectedAndCreatesNoEntry() {
    assertThrows(IllegalArgumentException.class, () -> wallet.topUp(Money.zero("EGP"), "TOPUP-1"));
    assertTrue(wallet.getPendingEntries().isEmpty());
    assertEquals(Money.zero("EGP"), wallet.getAvailable());
  }

  @Test
  void rejectsAmountInAnotherCurrency() {
    assertThrows(
        IllegalArgumentException.class,
        () -> wallet.topUp(new Money(BigDecimal.TEN, "USD"), "TOPUP-1"));
  }

  // ---- US-12 / FR-12: hold ----
  @Test
  void holdMovesMoneyFromAvailableToHeldWithTwoEntries() {
    wallet.topUp(egp("1000.00"), "TOPUP-1");

    FundsHold hold = wallet.hold("PAY-1", egp("352.50"));

    assertEquals(egp("647.50"), wallet.getAvailable());
    assertEquals(egp("352.50"), wallet.getHeld());
    assertEquals(FundsHoldStatus.ACTIVE, hold.getStatus());
    assertEquals("PAY-1", hold.getPaymentReference());
    assertEquals(egp("352.50"), hold.getAmount());
    assertEquals(wallet.getId(), hold.getWalletId());
    // top-up (1) + hold debit AVAILABLE + hold credit HELD
    assertEquals(3, wallet.getPendingEntries().size());
  }

  @Test
  void holdLargerThanAvailableThrowsAndLeavesWalletUntouched() {
    wallet.topUp(egp("100.00"), "TOPUP-1");

    assertThrows(InsufficientFundsException.class, () -> wallet.hold("PAY-1", egp("100.01")));

    assertEquals(egp("100.00"), wallet.getAvailable());
    assertEquals(Money.zero("EGP"), wallet.getHeld());
    assertEquals(1, wallet.getPendingEntries().size());
  }

  @Test
  void holdOfExactlyTheAvailableBalanceIsAllowedAndNeverGoesNegative() {
    wallet.topUp(egp("100.00"), "TOPUP-1");
    wallet.hold("PAY-1", egp("100.00"));
    assertEquals(Money.zero("EGP"), wallet.getAvailable());
    assertEquals(egp("100.00"), wallet.getHeld());
  }

  // ---- release (failed payment) ----
  @Test
  void releasingAHoldReturnsTheMoneyToAvailable() {
    wallet.topUp(egp("200.00"), "TOPUP-1");
    FundsHold hold = wallet.hold("PAY-1", egp("150.00"));

    wallet.release(hold);

    assertEquals(egp("200.00"), wallet.getAvailable());
    assertEquals(Money.zero("EGP"), wallet.getHeld());
    assertEquals(FundsHoldStatus.RELEASED, hold.getStatus());
  }

  // ---- capture (payment completed) ----
  @Test
  void capturingAHoldSpendsTheHeldMoneyAndLeavesAvailableUnchanged() {
    wallet.topUp(egp("200.00"), "TOPUP-1");
    FundsHold hold = wallet.hold("PAY-1", egp("150.00"));

    wallet.capture(hold);

    assertEquals(egp("50.00"), wallet.getAvailable());
    assertEquals(Money.zero("EGP"), wallet.getHeld());
    assertEquals(FundsHoldStatus.CAPTURED, hold.getStatus());
    LedgerEntry last = wallet.getPendingEntries().get(wallet.getPendingEntries().size() - 1);
    assertEquals(LedgerEntryType.CAPTURE, last.getType());
    assertEquals(BalanceBucket.HELD, last.getBucket());
    assertEquals(EntryDirection.DEBIT, last.getDirection());
  }

  @Test
  void aHoldCanOnlyBeSettledOnce() {
    wallet.topUp(egp("200.00"), "TOPUP-1");
    FundsHold hold = wallet.hold("PAY-1", egp("150.00"));
    wallet.capture(hold);

    assertThrows(IllegalStateException.class, () -> wallet.release(hold));
    assertThrows(IllegalStateException.class, () -> wallet.capture(hold));
    assertEquals(egp("50.00"), wallet.getAvailable());
  }

  // ---- refund of a completed payment (FR-27) and agent commission ----
  @Test
  void refundCreditsAvailableWithACompensatingEntryReferencingTheRequest() {
    UUID refundId = UUID.randomUUID();

    LedgerEntry entry = wallet.creditRefund(refundId, "PAY-1", egp("352.50"));

    assertEquals(egp("352.50"), wallet.getAvailable());
    assertEquals(LedgerEntryType.REFUND, entry.getType());
    assertEquals(EntryDirection.CREDIT, entry.getDirection());
    assertEquals("REFUND-" + refundId, entry.getReference());
    assertEquals("PAY-1", entry.getPaymentReference());
  }

  @Test
  void commissionCreditsAvailable() {
    LedgerEntry entry = wallet.creditCommission("PAY-1", egp("1.00"));

    assertEquals(egp("1.00"), wallet.getAvailable());
    assertEquals(LedgerEntryType.COMMISSION, entry.getType());
    assertEquals("PAY-1", entry.getPaymentReference());
  }

  // ---- US-5 / NFR-C3: balances are exactly the sum of ledger entries ----
  @Test
  void balancesAlwaysEqualTheSumOfLedgerEntriesPerBucket() {
    wallet.topUp(egp("1000.00"), "TOPUP-1");
    FundsHold h1 = wallet.hold("PAY-1", egp("300.00"));
    FundsHold h2 = wallet.hold("PAY-2", egp("120.25"));
    wallet.capture(h1);
    wallet.release(h2);
    wallet.creditCommission("PAY-9", egp("0.75"));

    List<LedgerEntry> entries = wallet.getPendingEntries();
    assertEquals(0, sum(entries, BalanceBucket.AVAILABLE).compareTo(wallet.getAvailable().getAmount()));
    assertEquals(0, sum(entries, BalanceBucket.HELD).compareTo(wallet.getHeld().getAmount()));
  }

  // ---- loading from the database ----
  @Test
  void reconstitutedWalletKeepsDerivedBalancesAndHasNoPendingEntries() {
    UUID id = UUID.randomUUID();
    Wallet loaded = Wallet.reconstitute(id, UUID.randomUUID(), "EGP", egp("647.50"), egp("352.50"));

    assertEquals(egp("647.50"), loaded.getAvailable());
    assertEquals(egp("352.50"), loaded.getHeld());
    assertTrue(loaded.getPendingEntries().isEmpty());

    loaded.topUp(egp("2.50"), "TOPUP-2");
    assertEquals(egp("650.00"), loaded.getAvailable());
  }

  @Test
  void pendingEntriesListIsReadOnly() {
    wallet.topUp(egp("5"), "TOPUP-1");
    assertThrows(UnsupportedOperationException.class, () -> wallet.getPendingEntries().clear());
  }

  @Test
  void pendingEntriesCanBeClearedOnceTheRepositoryHasPersistedThem() {
    wallet.topUp(egp("5"), "TOPUP-1");
    wallet.clearPendingEntries();
    assertTrue(wallet.getPendingEntries().isEmpty());
    assertEquals(egp("5"), wallet.getAvailable());
  }
}
