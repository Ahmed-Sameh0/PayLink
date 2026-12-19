package com.paylink.accounts.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.application.exception.WalletNotFoundException;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.AccountRole;
import com.paylink.accounts.domain.BlockSource;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.support.InMemoryAccountRepository;
import com.paylink.accounts.support.InMemoryAuditLog;
import com.paylink.accounts.support.InMemoryWalletStore;
import com.paylink.accounts.support.TestUnitOfWork;
import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GetWalletOverviewTest {

  private InMemoryAccountRepository accounts;
  private InMemoryWalletStore store;
  private GetWalletOverview overview;
  private AccountHolder sara;
  private AccountHolder omar;
  private AccountHolder support;

  private static Money egp(String v) {
    return new Money(new BigDecimal(v), "EGP");
  }

  @BeforeEach
  void setUp() {
    accounts = new InMemoryAccountRepository();
    store = new InMemoryWalletStore();
    Clock clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC);
    overview = new GetWalletOverview(accounts, store, store);
    sara = AccountHolder.registerCustomer("Sara", "+201001234567", null, "h");
    omar = AccountHolder.registerCustomer("Omar", "+201009998887", null, "h");
    support = AccountHolder.registerStaff(AccountRole.SUPPORT, "Sup", "+201000000002", null, "h");
    accounts.save(sara);
    accounts.save(omar);
    accounts.save(support);
    Wallet w = Wallet.open(sara.getId(), "EGP");
    w.topUp(egp("1000.00"), "TOPUP-1");
    store.save(w);
    store.save(Wallet.open(omar.getId(), "EGP"));
    WalletService wallets =
        new WalletService(store, store, store, new InMemoryAuditLog(), new TestUnitOfWork(store), clock);
    wallets.holdFunds(sara.getId(), "PAY-1", egp("352.50"));
  }

  @Test
  void showsAvailableAndHeldAsTwoSeparateAmounts() {
    WalletOverview o = overview.execute(sara.getId(), sara.getId(), 20, 0);
    assertEquals(egp("647.50"), o.available());
    assertEquals(egp("352.50"), o.held());
    assertEquals("EGP", o.currency());
  }

  @Test
  void historyIsNewestFirstWithTypeAmountAndReference() {
    WalletOverview o = overview.execute(sara.getId(), sara.getId(), 20, 0);

    assertEquals(3, o.history().size());
    assertEquals(LedgerEntryType.HOLD, o.history().get(0).getType());
    assertEquals(LedgerEntryType.TOP_UP, o.history().get(2).getType());
    assertEquals("PAY-1", o.history().get(0).getReference());
  }

  @Test
  void historyIsPaged() {
    assertEquals(1, overview.execute(sara.getId(), sara.getId(), 1, 0).history().size());
    assertEquals(LedgerEntryType.TOP_UP,
        overview.execute(sara.getId(), sara.getId(), 1, 2).history().get(0).getType());
  }

  @Test
  void anotherCustomerIsNotAuthorized() {
    assertThrows(NotAuthorizedException.class, () -> overview.execute(omar.getId(), sara.getId(), 20, 0));
  }

  @Test
  void supportStaffCanViewAnyWallet() {
    assertEquals(egp("647.50"), overview.execute(support.getId(), sara.getId(), 20, 0).available());
  }

  @Test
  void aBlockedCustomerCanStillViewTheirBalanceAndHistory() {
    sara.block(BlockSource.SUPPORT, "manual", Instant.parse("2026-12-18T09:00:00Z"), null);
    assertEquals(3, overview.execute(sara.getId(), sara.getId(), 20, 0).history().size());
  }

  @Test
  void pageSizeMustBeBetweenOneAndOneHundred() {
    assertThrows(IllegalArgumentException.class, () -> overview.execute(sara.getId(), sara.getId(), 0, 0));
    assertThrows(IllegalArgumentException.class, () -> overview.execute(sara.getId(), sara.getId(), 101, 0));
    assertThrows(IllegalArgumentException.class, () -> overview.execute(sara.getId(), sara.getId(), 10, -1));
  }

  @Test
  void accountWithoutAWalletIsReported() {
    AccountHolder noWallet = AccountHolder.registerCustomer("X", "+201555555555", null, "h");
    accounts.save(noWallet);
    assertThrows(WalletNotFoundException.class,
        () -> overview.execute(noWallet.getId(), noWallet.getId(), 20, 0));
  }
}
