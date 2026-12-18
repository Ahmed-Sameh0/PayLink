package com.paylink.accounts.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WalletTopUpTest {

  private static Money egp(String v) {
    return new Money(new BigDecimal(v), "EGP");
  }

  @Test
  void cardTopUpStartsPendingWithoutAnAgent() {
    WalletTopUp t = WalletTopUp.card(UUID.randomUUID(), egp("500.00"));
    assertEquals(TopUpStatus.PENDING, t.getStatus());
    assertEquals(TopUpMethod.SIMULATED_CARD, t.getMethod());
    assertNull(t.getAgentId());
  }

  @Test
  void agentCashTopUpIsLinkedToTheAgent() {
    UUID agent = UUID.randomUUID();
    WalletTopUp t = WalletTopUp.agentCash(UUID.randomUUID(), egp("200.00"), agent);
    assertEquals(TopUpMethod.AGENT_CASH, t.getMethod());
    assertEquals(agent, t.getAgentId());
  }

  @Test
  void amountMustBeGreaterThanZero() {
    assertThrows(IllegalArgumentException.class,
        () -> WalletTopUp.card(UUID.randomUUID(), Money.zero("EGP")));
  }

  @Test
  void succeededAndFailedAreFinal() {
    WalletTopUp ok = WalletTopUp.card(UUID.randomUUID(), egp("10"));
    ok.markSucceeded();
    assertEquals(TopUpStatus.SUCCEEDED, ok.getStatus());
    assertThrows(IllegalStateException.class, () -> ok.markFailed("late"));

    WalletTopUp bad = WalletTopUp.card(UUID.randomUUID(), egp("10"));
    bad.markFailed("card declined");
    assertEquals(TopUpStatus.FAILED, bad.getStatus());
    assertEquals("card declined", bad.getFailureReason());
    assertThrows(IllegalStateException.class, bad::markSucceeded);
  }
}
