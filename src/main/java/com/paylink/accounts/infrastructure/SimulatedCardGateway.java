package com.paylink.accounts.infrastructure;

import com.paylink.accounts.application.ports.CardGatewayPort;
import com.paylink.shared.domain.Money;

/** Fake card processor: tokens starting with "DECLINED" (or blank ones) are declined. */
public class SimulatedCardGateway implements CardGatewayPort {

  @Override
  public CardAuthorization authorize(String cardToken, Money amount) {
    if (cardToken == null || cardToken.isBlank() || cardToken.startsWith("DECLINED")) {
      return CardAuthorization.decline("card declined by issuer");
    }
    return CardAuthorization.approve();
  }
}
