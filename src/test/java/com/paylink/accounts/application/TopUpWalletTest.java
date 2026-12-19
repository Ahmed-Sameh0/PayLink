package com.paylink.accounts.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.accounts.application.exception.AccountNotFoundException;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.domain.TopUpMethod;
import com.paylink.accounts.domain.TopUpStatus;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.domain.WalletTopUp;
import com.paylink.accounts.support.FakeCardGateway;
import com.paylink.accounts.support.InMemoryAccountRepository;
import com.paylink.accounts.support.InMemoryAuditLog;
import com.paylink.accounts.support.InMemoryWalletStore;
import com.paylink.accounts.support.TestUnitOfWork;
import com.paylink.shared.audit.ActorType;
import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TopUpWalletTest {

  private InMemoryAccountRepository accounts;
  private InMemoryWalletStore store;
  private InMemoryAuditLog audit;
  private TopUpWallet topUp;
  private AccountHolder customer;
  private AccountHolder agent;

  private static Money egp(String v) {
    return new Money(new BigDecimal(v), "EGP");
  }

  @BeforeEach
  void setUp() {
    accounts = new InMemoryAccountRepository();
    store = new InMemoryWalletStore();
    audit = new InMemoryAuditLog();
    Clock clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC);
    topUp = new TopUpWallet(accounts, store, store, new FakeCardGateway(), audit,
        new TestUnitOfWork(store), clock);
    customer = AccountHolder.registerCustomer("Sara", "+201001234567", null, "h");
    agent = AccountHolder.registerAgent("Shop", "+201112223334", null, "h", "TERM-7");
    accounts.save(customer);
    accounts.save(agent);
    store.save(Wallet.open(customer.getId(), "EGP"));
  }

  private Wallet wallet() {
    return store.findByOwnerId(customer.getId()).orElseThrow();
  }

  @Test
  void successfulCardTopUpCreatesOneLedgerEntryAndRaisesTheBalance() {
    WalletTopUp result = topUp.byCard(customer.getId(), egp("500.00"), "tok_ok");

    assertEquals(TopUpStatus.SUCCEEDED, result.getStatus());
    assertEquals(egp("500.00"), wallet().getAvailable());
    assertEquals(1, store.allEntries().size());
    LedgerEntry e = store.allEntries().get(0);
    assertEquals(LedgerEntryType.TOP_UP, e.getType());
    assertEquals(result.ledgerReference(), e.getReference());
    assertEquals(1, audit.records().size());
    assertEquals(customer.getId().toString(), audit.records().get(0).actorId());
    assertEquals(ActorType.USER, audit.records().get(0).actorType());
  }

  @Test
  void declinedCardIsRecordedAsFailedWithNoLedgerEntryAndNoBalanceChange() {
    WalletTopUp result = topUp.byCard(customer.getId(), egp("500.00"), "DECLINED");

    assertEquals(TopUpStatus.FAILED, result.getStatus());
    assertEquals("card declined by issuer", result.getFailureReason());
    assertTrue(store.allEntries().isEmpty());
    assertEquals(Money.zero("EGP"), wallet().getAvailable());
    assertEquals(1, store.topUps().size());
    assertTrue(audit.records().isEmpty());
  }

  @Test
  void zeroAmountIsRejectedBeforeAnythingIsRecorded() {
    assertThrows(IllegalArgumentException.class,
        () -> topUp.byCard(customer.getId(), Money.zero("EGP"), "tok_ok"));
    assertTrue(store.allEntries().isEmpty());
    assertTrue(store.topUps().isEmpty());
  }

  @Test
  void agentCashTopUpCreditsTheCustomerAndIsLinkedToTheAgent() {
    WalletTopUp result = topUp.byAgentCash(agent.getId(), customer.getId(), egp("200.00"));

    assertEquals(TopUpStatus.SUCCEEDED, result.getStatus());
    assertEquals(TopUpMethod.AGENT_CASH, result.getMethod());
    assertEquals(agent.getId(), result.getAgentId());
    assertEquals(egp("200.00"), wallet().getAvailable());
    assertEquals(1, store.allEntries().size());
    assertEquals(agent.getId().toString(), audit.records().get(0).actorId());
  }

  @Test
  void onlyAgentsCanTakeCashAndOnlyCustomersCanUseACard() {
    assertThrows(NotAuthorizedException.class,
        () -> topUp.byAgentCash(customer.getId(), customer.getId(), egp("10")));
    assertThrows(NotAuthorizedException.class,
        () -> topUp.byCard(agent.getId(), egp("10"), "tok_ok"));
    assertTrue(store.allEntries().isEmpty());
  }

  @Test
  void unknownAccountsAreReported() {
    assertThrows(AccountNotFoundException.class,
        () -> topUp.byAgentCash(agent.getId(), java.util.UUID.randomUUID(), egp("10")));
    assertThrows(AccountNotFoundException.class,
        () -> topUp.byCard(java.util.UUID.randomUUID(), egp("10"), "tok_ok"));
  }
}
