package com.paylink.accounts.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AccountHolderTest {

  private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");

  private static AccountHolder customer() {
    return AccountHolder.registerCustomer("Sara Ali", "+201001234567", "sara@example.com", "hash");
  }

  // ---- US-1 registration ----
  @Test
  void newCustomerIsBasicAndNotBlocked() {
    AccountHolder c = customer();

    assertEquals(AccountRole.CUSTOMER, c.getRole());
    assertEquals(VerificationLevel.BASIC, c.getVerificationLevel());
    assertFalse(c.isBlocked(NOW));
    assertEquals("Sara Ali", c.getFullName());
  }

  @Test
  void phoneNumberIsNormalisedSoFormattingCannotCreateDuplicates() {
    AccountHolder c = AccountHolder.registerCustomer("Sara", " +20 100-123 4567 ", null, "hash");
    assertEquals("+201001234567", c.getPhone());
  }

  @Test
  void invalidPhoneOrBlankNameIsRejected() {
    assertThrows(IllegalArgumentException.class,
        () -> AccountHolder.registerCustomer("Sara", "12ab", null, "hash"));
    assertThrows(IllegalArgumentException.class,
        () -> AccountHolder.registerCustomer("  ", "+201001234567", null, "hash"));
    assertThrows(IllegalArgumentException.class,
        () -> AccountHolder.registerCustomer("Sara", "+201001234567", null, " "));
  }

  @Test
  void agentNeedsATerminalId() {
    AccountHolder agent =
        AccountHolder.registerAgent("Shop 7", "+201112223334", null, "hash", "TERM-7");
    assertEquals(AccountRole.AGENT, agent.getRole());
    assertEquals("TERM-7", agent.getTerminalId());
    assertThrows(IllegalArgumentException.class,
        () -> AccountHolder.registerAgent("Shop 7", "+201112223334", null, "hash", " "));
  }

  // ---- US-2 upgrade ----
  @Test
  void basicCustomerCanBeUpgradedToVerified() {
    AccountHolder c = customer();
    c.upgradeToVerified();
    assertEquals(VerificationLevel.VERIFIED, c.getVerificationLevel());
  }

  @Test
  void alreadyVerifiedOrNonCustomerCannotBeUpgraded() {
    AccountHolder c = customer();
    c.upgradeToVerified();
    assertThrows(IllegalStateException.class, c::upgradeToVerified);

    AccountHolder agent =
        AccountHolder.registerAgent("Shop 7", "+201112223334", null, "hash", "TERM-7");
    assertThrows(IllegalStateException.class, agent::upgradeToVerified);
  }

  // ---- US-21 / FR-19 blocks ----
  @Test
  void supportBlockLastsUntilSupportUnblocks() {
    AccountHolder c = customer();
    c.block(BlockSource.SUPPORT, "suspicious activity", NOW, null);

    assertTrue(c.isBlocked(NOW));
    assertTrue(c.isBlocked(NOW.plus(Duration.ofDays(30))));
  }

  @Test
  void velocityBlockExpiresAfterTenMinutes() {
    AccountHolder c = customer();
    c.block(BlockSource.VELOCITY, "more than 5 payments in 60s", NOW, NOW.plus(Duration.ofMinutes(10)));

    assertTrue(c.isBlocked(NOW.plus(Duration.ofMinutes(9)).plusSeconds(59)));
    assertFalse(c.isBlocked(NOW.plus(Duration.ofMinutes(10))));
  }

  @Test
  void unblockLiftsEveryActiveBlockIncludingVelocityBlocks() {
    AccountHolder c = customer();
    c.block(BlockSource.VELOCITY, "velocity", NOW, NOW.plus(Duration.ofMinutes(10)));
    c.block(BlockSource.SUPPORT, "manual", NOW, null);

    c.unblock(NOW.plusSeconds(30));

    assertFalse(c.isBlocked(NOW.plusSeconds(31)));
  }

  @Test
  void supportBlockSurvivesTheExpiryOfAnEarlierVelocityBlock() {
    AccountHolder c = customer();
    c.block(BlockSource.VELOCITY, "velocity", NOW, NOW.plus(Duration.ofMinutes(10)));
    c.block(BlockSource.SUPPORT, "manual", NOW.plusSeconds(60), null);

    assertTrue(c.isBlocked(NOW.plus(Duration.ofMinutes(20))));
  }

  @Test
  void blockHistoryIsKeptAfterUnblocking() {
    AccountHolder c = customer();
    c.block(BlockSource.SUPPORT, "manual", NOW, null);
    c.unblock(NOW.plusSeconds(5));

    assertEquals(1, c.getBlocks().size());
    assertEquals("manual", c.getBlocks().get(0).getReason());
  }

  @Test
  void blockNeedsAReasonAndUnblockNeedsAnActiveBlock() {
    AccountHolder c = customer();
    assertThrows(IllegalArgumentException.class, () -> c.block(BlockSource.SUPPORT, " ", NOW, null));
    assertThrows(IllegalStateException.class, () -> c.unblock(NOW));
  }

  @Test
  void blockingAnAlreadySupportBlockedAccountDoesNotCreateADuplicate() {
    AccountHolder c = customer();
    c.block(BlockSource.SUPPORT, "manual", NOW, null);
    c.block(BlockSource.SUPPORT, "again", NOW.plusSeconds(5), null);
    assertEquals(1, c.getBlocks().size());
  }
}
