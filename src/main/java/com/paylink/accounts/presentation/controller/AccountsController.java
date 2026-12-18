package com.paylink.accounts.presentation.controller;

import com.paylink.accounts.application.AccountAdministration;
import com.paylink.accounts.application.AccountQueries;
import com.paylink.accounts.application.AuthenticateAccount;
import com.paylink.accounts.application.RegisterAccount;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.presentation.dto.AccountResponse;
import com.paylink.accounts.presentation.dto.LoginRequest;
import com.paylink.accounts.presentation.dto.ReasonRequest;
import com.paylink.accounts.presentation.dto.RegisterAgentRequest;
import com.paylink.accounts.presentation.dto.RegisterCustomerRequest;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Accounts API. The caller's identity is passed in the X-Account-Id header until a real login token
 * (JWT) is added; every use case still checks that account's role.
 */
@RestController
@RequestMapping("/api/accounts")
public class AccountsController {

  static final String CALLER = "X-Account-Id";

  private final RegisterAccount registerAccount;
  private final AuthenticateAccount authenticate;
  private final AccountAdministration administration;
  private final AccountQueries queries;
  private final Clock clock;

  public AccountsController(
      RegisterAccount registerAccount,
      AuthenticateAccount authenticate,
      AccountAdministration administration,
      AccountQueries queries,
      Clock clock) {
    this.registerAccount = registerAccount;
    this.authenticate = authenticate;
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
      @RequestHeader(CALLER) UUID adminId, @RequestBody RegisterAgentRequest r) {
    AccountHolder account =
        registerAccount
            .registerAgent(adminId, r.fullName(), r.phone(), r.email(), r.password(), r.terminalId())
            .account();
    return ResponseEntity.status(HttpStatus.CREATED).body(AccountResponse.from(account, clock.instant()));
  }

  @PostMapping("/login")
  public AccountResponse login(@RequestBody LoginRequest r) {
    return AccountResponse.from(authenticate.execute(r.phone(), r.password()), clock.instant());
  }

  @GetMapping("/{id}")
  public AccountResponse get(@PathVariable UUID id) {
    return AccountResponse.from(queries.get(id), clock.instant());
  }

  @PostMapping("/{id}/verify")
  public AccountResponse verify(
      @RequestHeader(CALLER) UUID adminId, @PathVariable UUID id, @RequestBody ReasonRequest r) {
    administration.upgradeToVerified(adminId, id, r.reason());
    return AccountResponse.from(queries.get(id), clock.instant());
  }

  @PostMapping("/{id}/block")
  public AccountResponse block(
      @RequestHeader(CALLER) UUID actorId, @PathVariable UUID id, @RequestBody ReasonRequest r) {
    administration.block(actorId, id, r.reason());
    return AccountResponse.from(queries.get(id), clock.instant());
  }

  @PostMapping("/{id}/unblock")
  public AccountResponse unblock(
      @RequestHeader(CALLER) UUID actorId, @PathVariable UUID id, @RequestBody ReasonRequest r) {
    administration.unblock(actorId, id, r.reason());
    return AccountResponse.from(queries.get(id), clock.instant());
  }
}
