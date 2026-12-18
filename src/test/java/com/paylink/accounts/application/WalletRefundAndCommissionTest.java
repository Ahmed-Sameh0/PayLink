package com.paylink.accounts.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.accounts.application.exception.WalletNotFoundException;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.support.InMemoryAuditLog;
import com.paylink.accounts.support.InMemoryWalletStore;
import com.paylink.accounts.support.TestUnitOfWork;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WalletRefundAndCommissionTest {

  private InMemoryWalletStore store;
  private InMemoryAuditLog audit;
  private WalletService service;
  private UUID customerId;
  private UUID agentId;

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
    agentId = UUID.randomUUID();
    open(customerId, "1000.00");
    open(agentId, "0.01");
  }

  private void open(UUID owner, String amount) {
    Wallet w = Wallet.open(owner, "EGP");
    w.topUp(egp(amount), "TOPUP-SEED-" + owner);
    store.save(w);
  }

  private Wallet reload(UUID owner) {
    return store.findByOwnerId(owner).orElseThrow();
  }

  private void completedPayment(String ref, String total) {
    service.holdFunds(customerId, ref, egp(total));
    service.captureFunds(ref, egp(total));
  }

  // ---------------- FR-27: refund of a COMPLETED payment ----------------
  @Test
  void approvedRefundCreditsTheCustomerWithACompensatingEntry() {
    completedPayment("PAY-1", "352.50");
    UUID refundId = UUID.randomUUID();

    assertTrue(service.creditRefund(refundId, "PAY-1", egp("352.50")));

    assertEquals(egp("1000.00"), reload(customerId).getAvailable());
    LedgerEntry refund =
        store.allEntries().stream().filter(e -> e.getType() == LedgerEntryType.REFUND).findFirst().orElseThrow();
    assertEquals("REFUND-" + refundId, refund.getReference());
    assertEquals("PAY-1", refund.getPaymentReference());
    assertTrue(audit.records().stream().anyMatch(r -> r.entityId().equals(refund.getId().toString())));
  }

  @Test
  void theSameRefundRequestIsNeverCreditedTwice() {
    completedPayment("PAY-1", "352.50");
    UUID refundId = UUID.randomUUID();

    assertTrue(service.creditRefund(refundId, "PAY-1", egp("352.50")));
    assertTrue(service.creditRefund(refundId, "PAY-1", egp("352.50")));

    assertEquals(egp("1000.00"), reload(customerId).getAvailable());
    long refunds = store.allEntries().stream().filter(e -> e.getType() == LedgerEntryType.REFUND).count();
    assertEquals(1, refunds);
  }

  @Test
  void aPaymentCannotBeRefundedMoreThanItsTotalAcrossRequests() {
    completedPayment("PAY-1", "100.00");

    assertTrue(service.creditRefund(UUID.randomUUID(), "PAY-1", egp("100.00")));
    assertFalse(service.creditRefund(UUID.randomUUID(), "PAY-1", egp("1.00")));

    assertEquals(egp("1000.00"), reload(customerId).getAvailable());
  }

  @Test
  void onlyCompletedPaymentsCanBeRefundedThroughTheWallet() {
    service.holdFunds(customerId, "PAY-ACTIVE", egp("10.00"));
    service.holdFunds(customerId, "PAY-RELEASED", egp("20.00"));
    service.releaseFunds("PAY-RELEASED", egp("20.00"));
    BigDecimal availableBefore = reload(customerId).getAvailable().getAmount();

    assertFalse(service.creditRefund(UUID.randomUUID(), "PAY-ACTIVE", egp("10.00")));
    assertFalse(service.creditRefund(UUID.randomUUID(), "PAY-RELEASED", egp("20.00")));
    assertFalse(service.creditRefund(UUID.randomUUID(), "UNKNOWN", egp("1.00")));

    assertEquals(0, availableBefore.compareTo(reload(customerId).getAvailable().getAmount()));
  }

  @Test
  void refundLargerThanThePaymentTotalIsRejected() {
    completedPayment("PAY-1", "100.00");
    assertFalse(service.creditRefund(UUID.randomUUID(), "PAY-1", egp("100.01")));
  }

  // ---------------- FR-17: agent commission ----------------
  @Test
  void commissionIsCreditedToTheAgentWalletOncePerPayment() {
    assertTrue(service.creditCommission(agentId, "PAY-1", egp("1.00")));
    assertTrue(service.creditCommission(agentId, "PAY-1", egp("1.00")));

    assertEquals(egp("1.01"), reload(agentId).getAvailable());
    List<LedgerEntry> commissions =
        store.allEntries().stream().filter(e -> e.getType() == LedgerEntryType.COMMISSION).toList();
    assertEquals(1, commissions.size());
    assertEquals(1, audit.records().stream()
        .filter(r -> r.entityId().equals(commissions.get(0).getId().toString())).count());
  }

  @Test
  void commissionForAnAgentWithoutAWalletFails() {
    assertThrows(WalletNotFoundException.class,
        () -> service.creditCommission(UUID.randomUUID(), "PAY-1", egp("1.00")));
  }

  // ---------------- the port Person B already depends on ----------------
  @Test
  void theAdapterLetsPaymentProcessingReleaseAndRefundThroughItsOwnWalletPort() {
    WalletPort port = new PaymentWalletAdapter(service);

    service.holdFunds(customerId, "PAY-1", egp("50.00"));
    assertTrue(port.releaseFunds("PAY-1", egp("50.00")));
    assertEquals(egp("1000.00"), reload(customerId).getAvailable());

    completedPayment("PAY-2", "80.00");
    assertTrue(port.creditRefund(UUID.randomUUID(), "PAY-2", egp("80.00")));
    assertEquals(egp("1000.00"), reload(customerId).getAvailable());
  }
}
