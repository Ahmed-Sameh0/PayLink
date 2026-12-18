package com.paylink.accounts.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.support.FakePasswordHasher;
import com.paylink.accounts.support.InMemoryAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthenticateAccountTest {

  private AuthenticateAccount authenticate;
  private AccountHolder sara;

  @BeforeEach
  void setUp() {
    InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    FakePasswordHasher hasher = new FakePasswordHasher();
    sara = AccountHolder.registerCustomer("Sara", "+201001234567", null, hasher.hash("s3cret-pass"));
    accounts.save(sara);
    authenticate = new AuthenticateAccount(accounts, hasher);
  }

  @Test
  void correctCredentialsReturnTheAccountEvenWithDifferentPhoneFormatting() {
    assertEquals(sara.getId(), authenticate.execute("+20 100 123 4567", "s3cret-pass").getId());
  }

  @Test
  void wrongPasswordAndUnknownPhoneGiveTheSameGenericError() {
    NotAuthorizedException wrong =
        assertThrows(NotAuthorizedException.class, () -> authenticate.execute("+201001234567", "nope"));
    NotAuthorizedException unknown =
        assertThrows(NotAuthorizedException.class, () -> authenticate.execute("+201999999999", "s3cret-pass"));
    assertEquals(wrong.getMessage(), unknown.getMessage());
  }
}
