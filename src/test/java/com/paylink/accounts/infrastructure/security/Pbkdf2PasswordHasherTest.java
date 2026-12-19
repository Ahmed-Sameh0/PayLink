package com.paylink.accounts.infrastructure.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class Pbkdf2PasswordHasherTest {

  private final Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();

  @Test
  void hashIsNotThePasswordAndVerifiesTheRightOne() {
    String hash = hasher.hash("s3cret-pass");
    assertNotEquals("s3cret-pass", hash);
    assertTrue(hasher.matches("s3cret-pass", hash));
    assertFalse(hasher.matches("S3cret-pass", hash));
  }

  @Test
  void samePasswordGetsADifferentSaltEveryTime() {
    assertNotEquals(hasher.hash("s3cret-pass"), hasher.hash("s3cret-pass"));
  }

  @Test
  void malformedStoredHashesNeverMatch() {
    assertFalse(hasher.matches("x", "not-a-hash"));
    assertFalse(hasher.matches("x", ""));
  }
}
