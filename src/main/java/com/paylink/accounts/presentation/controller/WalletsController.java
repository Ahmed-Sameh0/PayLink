package com.paylink.accounts.presentation.controller;

import com.paylink.accounts.application.GetWalletOverview;
import com.paylink.accounts.application.TopUpWallet;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.domain.AccountRole;
import com.paylink.accounts.domain.TopUpStatus;
import com.paylink.accounts.domain.WalletTopUp;
import com.paylink.accounts.presentation.dto.CardTopUpRequest;
import com.paylink.accounts.presentation.dto.CashTopUpRequest;
import com.paylink.accounts.presentation.dto.LedgerEntryResponse;
import com.paylink.accounts.presentation.dto.TopUpResponse;
import com.paylink.accounts.presentation.dto.WalletResponse;
import com.paylink.shared.domain.Money;
import com.paylink.shared.security.AuthenticatedCaller;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wallets")
public class WalletsController {

  private final GetWalletOverview overview;
  private final TopUpWallet topUpWallet;

  public WalletsController(GetWalletOverview overview, TopUpWallet topUpWallet) {
    this.overview = overview;
    this.topUpWallet = topUpWallet;
  }

  @GetMapping("/{ownerId}")
  public WalletResponse balances(
      @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller,
      @PathVariable UUID ownerId) {
    return WalletResponse.from(overview.execute(caller.accountId(), ownerId, 1, 0));
  }

  @GetMapping("/{ownerId}/history")
  public List<LedgerEntryResponse> history(
      @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller,
      @PathVariable UUID ownerId,
      @RequestParam(defaultValue = "20") int limit,
      @RequestParam(defaultValue = "0") int offset) {
    return overview.execute(caller.accountId(), ownerId, limit, offset).history().stream()
        .map(LedgerEntryResponse::from)
        .toList();
  }

  /** A customer tops up their own wallet by simulated card. 422 when the card is declined. */
  @PostMapping("/{ownerId}/top-ups/card")
  public ResponseEntity<TopUpResponse> topUpByCard(
      @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller,
      @PathVariable UUID ownerId,
      @RequestBody CardTopUpRequest r) {
    if (!caller.accountId().equals(ownerId)) {
      throw new NotAuthorizedException("You can only top up your own wallet by card");
    }
    WalletTopUp topUp = topUpWallet.byCard(ownerId, money(r.amount(), r.currency()), r.cardToken());
    return respond(topUp);
  }

  /** An agent takes cash from the customer who owns this wallet. */
  @PostMapping("/{ownerId}/top-ups/cash")
  public ResponseEntity<TopUpResponse> topUpByAgentCash(
      @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller,
      @PathVariable UUID ownerId,
      @RequestBody CashTopUpRequest r) {
    if (!caller.hasRole(AccountRole.AGENT)) {
      throw new NotAuthorizedException("Only agents can take cash top-ups");
    }
    return respond(
        topUpWallet.byAgentCash(caller.accountId(), ownerId, money(r.amount(), r.currency())));
  }

  private static ResponseEntity<TopUpResponse> respond(WalletTopUp topUp) {
    HttpStatus status =
        topUp.getStatus() == TopUpStatus.SUCCEEDED ? HttpStatus.CREATED : HttpStatus.UNPROCESSABLE_ENTITY;
    return ResponseEntity.status(status).body(TopUpResponse.from(topUp));
  }

  private static Money money(BigDecimal amount, String currency) {
    return new Money(amount, currency == null || currency.isBlank() ? "EGP" : currency);
  }
}
