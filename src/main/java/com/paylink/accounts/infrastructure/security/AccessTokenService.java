package com.paylink.accounts.infrastructure.security;

import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.AccountRole;
import com.paylink.shared.security.AuthenticatedCaller;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Issues short-lived, signed bearer tokens without adding an external identity dependency. */
public final class AccessTokenService {

  private static final String HMAC_ALGORITHM = "HmacSHA256";
  private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
  private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

  private final byte[] secret;
  private final Duration lifetime;
  private final Clock clock;

  public AccessTokenService(String secret, Duration lifetime, Clock clock) {
    Objects.requireNonNull(secret);
    if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
      throw new IllegalArgumentException("The access-token secret must contain at least 32 bytes");
    }
    if (lifetime == null || lifetime.isNegative() || lifetime.isZero()) {
      throw new IllegalArgumentException("The access-token lifetime must be positive");
    }
    this.secret = secret.getBytes(StandardCharsets.UTF_8);
    this.lifetime = lifetime;
    this.clock = Objects.requireNonNull(clock);
  }

  public IssuedToken issue(AccountHolder account) {
    Instant expiresAt = clock.instant().plus(lifetime);
    String payload =
        account.getId() + "|" + account.getRole().name() + "|" + expiresAt.getEpochSecond();
    String encodedPayload = ENCODER.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
    String token = encodedPayload + "." + ENCODER.encodeToString(sign(encodedPayload));
    return new IssuedToken(token, expiresAt);
  }

  public AuthenticatedCaller verify(String token) {
    if (token == null) {
      throw new InvalidAccessTokenException();
    }
    String[] parts = token.split("\\.", -1);
    if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
      throw new InvalidAccessTokenException();
    }
    try {
      byte[] suppliedSignature = DECODER.decode(parts[1]);
      if (!MessageDigest.isEqual(sign(parts[0]), suppliedSignature)) {
        throw new InvalidAccessTokenException();
      }
      String[] fields =
          new String(DECODER.decode(parts[0]), StandardCharsets.UTF_8).split("\\|", -1);
      if (fields.length != 3) {
        throw new InvalidAccessTokenException();
      }
      UUID accountId = UUID.fromString(fields[0]);
      AccountRole role = AccountRole.valueOf(fields[1]);
      Instant expiresAt = Instant.ofEpochSecond(Long.parseLong(fields[2]));
      if (!clock.instant().isBefore(expiresAt)) {
        throw new InvalidAccessTokenException();
      }
      return new AuthenticatedCaller(accountId, role);
    } catch (IllegalArgumentException e) {
      throw new InvalidAccessTokenException();
    }
  }

  private byte[] sign(String payload) {
    try {
      Mac mac = Mac.getInstance(HMAC_ALGORITHM);
      mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
      return mac.doFinal(payload.getBytes(StandardCharsets.US_ASCII));
    } catch (java.security.GeneralSecurityException e) {
      throw new IllegalStateException("HMAC-SHA256 is unavailable", e);
    }
  }

  public record IssuedToken(String value, Instant expiresAt) {}

  public static final class InvalidAccessTokenException extends RuntimeException {
    public InvalidAccessTokenException() {
      super("Invalid or expired access token");
    }
  }
}
