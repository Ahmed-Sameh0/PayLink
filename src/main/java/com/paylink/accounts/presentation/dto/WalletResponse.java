package com.paylink.accounts.presentation.dto;

import com.paylink.accounts.application.WalletOverview;
import java.math.BigDecimal;
import java.util.UUID;

public record WalletResponse(UUID ownerId, String currency, BigDecimal available, BigDecimal held) {

  public static WalletResponse from(WalletOverview o) {
    return new WalletResponse(o.ownerId(), o.currency(), o.available().getAmount(), o.held().getAmount());
  }
}
