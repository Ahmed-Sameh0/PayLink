package com.paylink.accounts.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.accounts.application.exception.AccountNotFoundException;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.application.exception.PhoneAlreadyRegisteredException;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.AccountRole;
import com.paylink.accounts.domain.VerificationLevel;
import com.paylink.accounts.support.InMemoryAccountRepository;
import com.paylink.accounts.support.InMemoryAuditLog;
import com.paylink.accounts.support.InMemoryWalletStore;
import com.paylink.accounts.support.FakePasswordHasher;
import com.paylink.accounts.support.TestUnitOfWork;
import com.paylink.shared.audit.ActorType;
import com.paylink.shared.domain.Money;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RegisterAccountTest {

  private InMemoryAccountRepository accounts;
  private InMemoryWalletStore wallets;
  private InMemoryAuditLog audit;
  private RegisterAccount register;

  @BeforeEach
  void setUp() {
    accounts = new InMemoryAccountRepository();
    wallets = new InMemoryWalletStore();
    audit = new InMemoryAuditLog();
    Clock clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC);
    register =
        new RegisterAccount(accounts, wallets, new FakePasswordHasher(), audit,
            new TestUnitOfWork(wallets), clock);
  }

  // ---- US-1 scenario 1 ----
  @Test
  void registeringCreatesABasicCustomerWithAnEmptyWallet() {
    RegisterAccount.Registration r =
        register.registerCustomer("Sara Ali", "+201001234567", "sara@example.com", "s3cret-pass");

    assertEquals(AccountRole.CUSTOMER, r.account().getRole());
    assertEquals(VerificationLevel.BASIC, r.account().getVerificationLevel());
    assertEquals(Money.zero("EGP"), r.wallet().getAvailable());
    assertEquals(Money.zero("EGP"), r.wallet().getHeld());
    assertEquals(r.account().getId(), r.wallet().getOwnerId());
    assertTrue(accounts.findById(r.account().getId()).isPresent());
    assertTrue(wallets.findByOwnerId(r.account().getId()).isPresent());
  }

  @Test
  void thePasswordIsStoredHashedNeverInPlainText() {
    RegisterAccount.Registration r =
        register.registerCustomer("Sara Ali", "+201001234567", null, "s3cret-pass");
    assertNotEquals("s3cret-pass", r.account().getPasswordHash());
  }

  // ---- US-1 scenario 2 ----
  @Test
  void aSecondRegistrationWithTheSamePhoneIsRejectedEvenIfFormattedDifferently() {
    register.registerCustomer("Sara Ali", "+201001234567", null, "s3cret-pass");

    assertThrows(PhoneAlreadyRegisteredException.class,
        () -> register.registerCustomer("Someone Else", "+20 100 123 4567", null, "other-pass1"));

    assertEquals(1, accounts.count());
    assertEquals(1, wallets.walletCount());
  }

  @Test
  void weakPasswordsAreRejectedAndNothingIsCreated() {
    assertThrows(IllegalArgumentException.class,
        () -> register.registerCustomer("Sara Ali", "+201001234567", null, "short"));
    assertEquals(0, accounts.count());
  }

  // ---- agents are created by an admin ----
  @Test
  void anAdminCanCreateAnAgentWithAWalletAndTheActionIsAudited() {
    AccountHolder admin = seedStaff(AccountRole.ADMIN, "+201000000001");

    RegisterAccount.Registration r =
        register.registerAgent(admin.getId(), "Shop 7", "+201112223334", null, "agent-pass1", "TERM-7");

    assertEquals(AccountRole.AGENT, r.account().getRole());
    assertEquals("TERM-7", r.account().getTerminalId());
    assertTrue(wallets.findByOwnerId(r.account().getId()).isPresent());
    assertEquals(1, audit.records().size());
    assertEquals("AGENT_REGISTERED", audit.records().get(0).action());
    assertEquals(admin.getId().toString(), audit.records().get(0).actorId());
    assertEquals(ActorType.USER, audit.records().get(0).actorType());
  }

  @Test
  void onlyAdminsCanCreateAgents() {
    AccountHolder support = seedStaff(AccountRole.SUPPORT, "+201000000002");
    assertThrows(NotAuthorizedException.class,
        () -> register.registerAgent(support.getId(), "Shop", "+201112223334", null, "agent-pass1", "T1"));
    assertThrows(AccountNotFoundException.class,
        () -> register.registerAgent(java.util.UUID.randomUUID(), "Shop", "+201112223334", null,
            "agent-pass1", "T1"));
    assertEquals(1, accounts.count());
  }

  private AccountHolder seedStaff(AccountRole role, String phone) {
    AccountHolder staff = AccountHolder.registerStaff(role, "Staff", phone, null, "hashed:x");
    accounts.save(staff);
    return staff;
  }
}
