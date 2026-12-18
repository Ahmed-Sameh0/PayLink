package com.paylink.accounts.support;

import com.paylink.accounts.application.ports.CardGatewayPort;
import com.paylink.shared.domain.Money;

/** Approves every card except the token "DECLINED". */
public class FakeCardGateway implements CardGatewayPort {

  @Override
  public CardAuthorization authorize(String cardToken, Money amount) {
    return "DECLINED".equals(cardToken)
        ? CardAuthorization.decline("card declined by issuer")
        : CardAuthorization.approve();
  }
}
