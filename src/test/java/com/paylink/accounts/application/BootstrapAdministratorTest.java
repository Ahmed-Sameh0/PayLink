package com.paylink.accounts.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.application.ports.PasswordHasher;
import com.paylink.accounts.application.ports.UnitOfWork;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.AccountRole;
import com.paylink.shared.audit.AuditLogPort;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BootstrapAdministratorTest {

  private AccountRepository accounts;
  private PasswordHasher hasher;
  private AuditLogPort audit;
  private BootstrapAdministrator bootstrap;

  @BeforeEach
  void setUp() {
    accounts = mock(AccountRepository.class);
    hasher = mock(PasswordHasher.class);
    audit = mock(AuditLogPort.class);
    UnitOfWork unitOfWork = new UnitOfWork() {
      @Override
      public <T> T execute(java.util.function.Supplier<T> work) {
        return work.get();
      }
    };
    bootstrap =
        new BootstrapAdministrator(
            accounts,
            hasher,
            audit,
            unitOfWork,
            Clock.fixed(Instant.parse("2025-01-01T00:00:00Z"), ZoneOffset.UTC));
  }

  @Test
  void createsAndAuditsTheConfiguredAdministrator() {
    when(accounts.findByPhone("+201001234567")).thenReturn(Optional.empty());
    when(hasher.hash("strong-password")).thenReturn("password-hash");

    AccountHolder result =
        bootstrap.execute("Initial Admin", "+20 100 123 4567", "strong-password");

    assertEquals(AccountRole.ADMIN, result.getRole());
    verify(accounts).save(result);
    verify(audit).record(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void reusesExistingAdministratorWithoutChangingItsPassword() {
    AccountHolder existing =
        AccountHolder.registerStaff(
            AccountRole.ADMIN, "Admin", "+201001234567", null, "existing-hash");
    when(accounts.findByPhone("+201001234567")).thenReturn(Optional.of(existing));

    assertEquals(existing, bootstrap.execute("Ignored", "+201001234567", "strong-password"));

    verify(accounts, never()).save(org.mockito.ArgumentMatchers.any());
    verify(hasher, never()).hash(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void refusesToTreatAnExistingCustomerAsTheBootstrapAdministrator() {
    AccountHolder customer =
        AccountHolder.registerCustomer("Sara", "+201001234567", null, "password-hash");
    when(accounts.findByPhone("+201001234567")).thenReturn(Optional.of(customer));

    assertThrows(
        NotAuthorizedException.class,
        () -> bootstrap.execute("Admin", "+201001234567", "strong-password"));
  }

  @Test
  void requiresStrongBootstrapPassword() {
    assertThrows(
        IllegalArgumentException.class,
        () -> bootstrap.execute("Admin", "+201001234567", "short"));
  }
}
