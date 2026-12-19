package com.paylink.integration.infrastructure.electroco;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Signs ElectroCo API v2 requests using HMAC-SHA256. */
public class ElectroCoV2Signer {

  private static final String ALGORITHM = "HmacSHA256";
  private final byte[] secretKey;

  /** Creates a signer using the configured ElectroCo v2 signing secret. */
  public ElectroCoV2Signer(String secret) {
    if (secret == null || secret.isBlank()) {
      throw new IllegalArgumentException("secret must not be blank");
    }
    this.secretKey = secret.getBytes(StandardCharsets.UTF_8);
  }

  /** Computes the lowercase hex HMAC-SHA256 signature for timestamp and payload. */
  public String sign(String timestamp, String payload) {
    try {
      Mac mac = Mac.getInstance(ALGORITHM);
      mac.init(new SecretKeySpec(secretKey, ALGORITHM));
      byte[] digest = mac.doFinal((timestamp + "." + payload).getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (GeneralSecurityException ex) {
      throw new IllegalStateException("Failed to sign ElectroCo v2 request", ex);
    }
  }
}