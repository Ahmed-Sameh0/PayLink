package com.paylink.accounts.application;

import com.paylink.payment.application.ports.WalletPort;
import com.paylink.shared.domain.Money;
import java.util.Objects;
import java.util.UUID;

/**
 * Implements the WalletPort that Payment Processing owns, on top of the wallet module. Payment
 * Processing therefore never sees wallets, ledgers or holds.
 */
public class PaymentWalletAdapter implements WalletPort {

  private final WalletService walletService;

  public PaymentWalletAdapter(WalletService walletService) {
    this.walletService = Objects.requireNonNull(walletService);
  }

  @Override
  public boolean holdFunds(UUID customerId, String paymentReference, Money amount) {
    return walletService.holdFunds(customerId, paymentReference, amount)
        == WalletService.HoldOutcome.HELD;
  }

  @Override
  public boolean captureFunds(String paymentReference, Money amount) {
    return walletService.captureFunds(paymentReference, amount);
  }

  @Override
  public boolean releaseFunds(String paymentReference, Money amount) {
    return walletService.releaseFunds(paymentReference, amount);
  }

  @Override
  public boolean creditRefund(UUID refundRequestId, String paymentReference, Money amount) {
    return walletService.creditRefund(refundRequestId, paymentReference, amount);
  }
}
