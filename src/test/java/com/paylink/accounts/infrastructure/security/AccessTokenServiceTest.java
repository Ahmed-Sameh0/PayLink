package com.paylink.accounts.infrastructure.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.AccountRole;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class AccessTokenServiceTest {

  private static final String SECRET = "a-long-test-secret-with-at-least-32-bytes";

  @Test
  void issuedTokenAuthenticatesCallerUntilExpiry() {
    Clock clock = Clock.fixed(Instant.parse("2025-01-01T00:00:00Z"), ZoneOffset.UTC);
    AccessTokenService service = new AccessTokenService(SECRET, Duration.ofMinutes(30), clock);
    AccountHolder account =
        AccountHolder.registerCustomer("Sara", "+201001234567", null, "password-hash");

    var issued = service.issue(account);
    var caller = service.verify(issued.value());

    assertEquals(account.getId(), caller.accountId());
    assertEquals(AccountRole.CUSTOMER, caller.role());
    assertEquals(clock.instant().plus(Duration.ofMinutes(30)), issued.expiresAt());
  }

  @Test
  void rejectsTamperedAndExpiredTokens() {
    Clock initialClock = Clock.fixed(Instant.parse("2025-01-01T00:00:00Z"), ZoneOffset.UTC);
    AccessTokenService service =
        new AccessTokenService(SECRET, Duration.ofMinutes(30), initialClock);
    AccountHolder account =
        AccountHolder.registerCustomer("Sara", "+201001234567", null, "password-hash");
    String issued = service.issue(account).value();

    String tampered =
        (issued.charAt(0) == 'A' ? "B" : "A") + issued.substring(1);
    assertThrows(
        AccessTokenService.InvalidAccessTokenException.class, () -> service.verify(tampered));

    AccessTokenService expiredService =
        new AccessTokenService(
            SECRET,
            Duration.ofMinutes(30),
            Clock.fixed(initialClock.instant().plus(Duration.ofMinutes(30)), ZoneOffset.UTC));
    assertThrows(
        AccessTokenService.InvalidAccessTokenException.class,
        () -> expiredService.verify(issued));
  }

  @Test
  void requiresStrongSecretAndPositiveLifetime() {
    Clock clock = Clock.systemUTC();
    assertThrows(
        IllegalArgumentException.class,
        () -> new AccessTokenService("short", Duration.ofMinutes(30), clock));
    assertThrows(
        IllegalArgumentException.class,
        () -> new AccessTokenService(SECRET, Duration.ZERO, clock));
  }
}
