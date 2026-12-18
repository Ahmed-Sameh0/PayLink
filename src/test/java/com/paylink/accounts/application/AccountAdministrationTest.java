package com.paylink.accounts.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.accounts.application.exception.AccountNotFoundException;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.AccountRole;
import com.paylink.accounts.domain.VerificationLevel;
import com.paylink.accounts.support.InMemoryAccountRepository;
import com.paylink.accounts.support.InMemoryAuditLog;
import com.paylink.shared.audit.ActorType;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccountAdministrationTest {

  private static final Instant T0 = Instant.parse("2026-12-18T10:00:00Z");

  private InMemoryAccountRepository accounts;
  private InMemoryAuditLog audit;
  private MutableClock clock;
  private AccountAdministration admin;
  private AccountQueries queries;
  private AccountHolder customer;
  private AccountHolder adminUser;
  private AccountHolder supportUser;

  /** A clock the test can move forward. */
  static class MutableClock extends Clock {
    private Instant now = T0;

    void advance(Duration d) {
      now = now.plus(d);
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return now;
    }
  }

  @BeforeEach
  void setUp() {
    accounts = new InMemoryAccountRepository();
    audit = new InMemoryAuditLog();
    clock = new MutableClock();
    admin = new AccountAdministration(accounts, audit, clock);
    queries = new AccountQueries(accounts, clock);
    customer = AccountHolder.registerCustomer("Sara", "+201001234567", null, "h");
    adminUser = AccountHolder.registerStaff(AccountRole.ADMIN, "Adm", "+201000000001", null, "h");
    supportUser = AccountHolder.registerStaff(AccountRole.SUPPORT, "Sup", "+201000000002", null, "h");
    accounts.save(customer);
    accounts.save(adminUser);
    accounts.save(supportUser);
  }

  // ---------------- US-2 ----------------
  @Test
  void adminUpgradesACustomerToVerifiedAndItIsAudited() {
    admin.upgradeToVerified(adminUser.getId(), customer.getId(), "KYC documents checked");

    assertEquals(VerificationLevel.VERIFIED, queries.verificationLevelOf(customer.getId()));
    assertEquals("CUSTOMER_VERIFIED", audit.records().get(0).action());
    assertEquals(adminUser.getId().toString(), audit.records().get(0).actorId());
    assertEquals("KYC documents checked", audit.records().get(0).reason());
  }

  @Test
  void nonAdminsCannotUpgrade() {
    assertThrows(NotAuthorizedException.class,
        () -> admin.upgradeToVerified(supportUser.getId(), customer.getId(), "why not"));
    assertEquals(VerificationLevel.BASIC, queries.verificationLevelOf(customer.getId()));
    assertTrue(audit.records().isEmpty());
  }

  // ---------------- US-21 ----------------
  @Test
  void supportBlocksWithAReasonAndItIsAuditedWithWhoWhenWhy() {
    admin.block(supportUser.getId(), customer.getId(), "stolen phone reported");

    assertTrue(queries.isBlocked(customer.getId()));
    var record = audit.records().get(0);
    assertEquals("ACCOUNT_BLOCKED", record.action());
    assertEquals(supportUser.getId().toString(), record.actorId());
    assertEquals("stolen phone reported", record.reason());
    assertEquals(T0, record.occurredAt());
  }

  @Test
  void customersCannotBlockAnyone() {
    assertThrows(NotAuthorizedException.class,
        () -> admin.block(customer.getId(), customer.getId(), "self"));
  }

  @Test
  void supportUnblockWorksImmediatelyEvenForVelocityBlocks() {
    admin.blockForVelocity(customer.getId(), Duration.ofMinutes(10), "more than 5 payments in 60s");
    assertTrue(queries.isBlocked(customer.getId()));

    admin.unblock(supportUser.getId(), customer.getId(), "customer verified by phone");

    assertFalse(queries.isBlocked(customer.getId()));
    assertEquals("ACCOUNT_UNBLOCKED", audit.records().get(audit.records().size() - 1).action());
  }

  @Test
  void velocityBlockLastsTenMinutesAndIsAuditedAsASystemAction() {
    admin.blockForVelocity(customer.getId(), Duration.ofMinutes(10), "more than 5 payments in 60s");

    clock.advance(Duration.ofMinutes(9));
    assertTrue(queries.isBlocked(customer.getId()));
    clock.advance(Duration.ofMinutes(1));
    assertFalse(queries.isBlocked(customer.getId()));
    assertEquals(ActorType.SYSTEM, audit.records().get(0).actorType());
    assertEquals("ACCOUNT_BLOCKED_VELOCITY", audit.records().get(0).action());
  }

  @Test
  void unblockingAnAccountThatIsNotBlockedFailsAndIsNotAudited() {
    assertThrows(IllegalStateException.class,
        () -> admin.unblock(supportUser.getId(), customer.getId(), "oops"));
    assertTrue(audit.records().isEmpty());
  }

  @Test
  void unknownAccountsAreReported() {
    assertThrows(AccountNotFoundException.class, () -> queries.isBlocked(UUID.randomUUID()));
    assertThrows(AccountNotFoundException.class,
        () -> admin.block(supportUser.getId(), UUID.randomUUID(), "x"));
  }

  @Test
  void aBlankReasonIsRejectedBeforeAnythingIsChanged() {
    assertThrows(IllegalArgumentException.class,
        () -> admin.block(supportUser.getId(), customer.getId(), " "));
    assertThrows(IllegalArgumentException.class,
        () -> admin.upgradeToVerified(adminUser.getId(), customer.getId(), ""));
    assertFalse(queries.isBlocked(customer.getId()));
    assertEquals(VerificationLevel.BASIC, queries.verificationLevelOf(customer.getId()));
    assertTrue(audit.records().isEmpty());
  }
}
