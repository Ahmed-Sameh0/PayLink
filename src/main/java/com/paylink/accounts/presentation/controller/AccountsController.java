package com.paylink.accounts.presentation.controller;

import com.paylink.accounts.application.AccountAdministration;
import com.paylink.accounts.application.AccountQueries;
import com.paylink.accounts.application.AuthenticateAccount;
import com.paylink.accounts.application.RegisterAccount;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.infrastructure.security.AccessTokenService;
import com.paylink.accounts.presentation.dto.AccountResponse;
import com.paylink.accounts.presentation.dto.LoginRequest;
import com.paylink.accounts.presentation.dto.LoginResponse;
import com.paylink.accounts.presentation.dto.ReasonRequest;
import com.paylink.accounts.presentation.dto.RegisterAgentRequest;
import com.paylink.accounts.presentation.dto.RegisterCustomerRequest;
import com.paylink.shared.security.AuthenticatedCaller;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
public class AccountsController {

  private final RegisterAccount registerAccount;
  private final AuthenticateAccount authenticate;
  private final AccessTokenService accessTokens;
  private final AccountAdministration administration;
  private final AccountQueries queries;
  private final Clock clock;

  public AccountsController(
      RegisterAccount registerAccount,
      AuthenticateAccount authenticate,
      AccessTokenService accessTokens,
      AccountAdministration administration,
      AccountQueries queries,
      Clock clock) {
    this.registerAccount = registerAccount;
    this.authenticate = authenticate;
    this.accessTokens = Objects.requireNonNull(accessTokens);
    this.administration = administration;
    this.queries = queries;
    this.clock = clock;
  }

  @PostMapping("/customers")
  public ResponseEntity<AccountResponse> registerCustomer(@RequestBody RegisterCustomerRequest r) {
    AccountHolder account =
        registerAccount.registerCustomer(r.fullName(), r.phone(), r.email(), r.password()).account();
    return ResponseEntity.status(HttpStatus.CREATED).body(AccountResponse.from(account, clock.instant()));
  }

  @PostMapping("/agents")
  public ResponseEntity<AccountResponse> registerAgent(
      @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller,
      @RequestBody RegisterAgentRequest r) {
    AccountHolder account =
        registerAccount
            .registerAgent(
                caller.accountId(), r.fullName(), r.phone(), r.email(), r.password(), r.terminalId())
            .account();
    return ResponseEntity.status(HttpStatus.CREATED).body(AccountResponse.from(account, clock.instant()));
  }

  @PostMapping("/login")
  public LoginResponse login(@RequestBody LoginRequest r) {
    AccountHolder account = authenticate.execute(r.phone(), r.password());
    var token = accessTokens.issue(account);
    return new LoginResponse(
        AccountResponse.from(account, clock.instant()), token.value(), "Bearer", token.expiresAt());
  }

  @GetMapping("/{id}")
  public AccountResponse get(
      @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller, @PathVariable UUID id) {
    if (!caller.accountId().equals(id) && !caller.isStaff()) {
      throw new NotAuthorizedException("You can only view your own account");
    }
    return AccountResponse.from(queries.get(id), clock.instant());
  }

  @PostMapping("/{id}/verify")
  public AccountResponse verify(
      @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller,
      @PathVariable UUID id,
      @RequestBody ReasonRequest r) {
    administration.upgradeToVerified(caller.accountId(), id, r.reason());
    return AccountResponse.from(queries.get(id), clock.instant());
  }

  @PostMapping("/{id}/block")
  public AccountResponse block(
      @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller,
      @PathVariable UUID id,
      @RequestBody ReasonRequest r) {
    administration.block(caller.accountId(), id, r.reason());
    return AccountResponse.from(queries.get(id), clock.instant());
  }

  @PostMapping("/{id}/unblock")
  public AccountResponse unblock(
      @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller,
      @PathVariable UUID id,
      @RequestBody ReasonRequest r) {
    administration.unblock(caller.accountId(), id, r.reason());
    return AccountResponse.from(queries.get(id), clock.instant());
  }
}
