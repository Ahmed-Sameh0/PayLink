package com.paylink.accounts.application.ports;

import com.paylink.shared.domain.Money;

/** Simulated card processor used for wallet top-ups. */
public interface CardGatewayPort {

  CardAuthorization authorize(String cardToken, Money amount);

  record CardAuthorization(boolean approved, String declineReason) {
    public static CardAuthorization approve() {
      return new CardAuthorization(true, null);
    }

    public static CardAuthorization decline(String reason) {
      return new CardAuthorization(false, reason);
    }
  }
}
