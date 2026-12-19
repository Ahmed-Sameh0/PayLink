package com.paylink.accounts.infrastructure.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.shared.security.AuthenticatedCaller;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class BearerTokenAuthenticationFilterTest {

  private static final String SECRET = "a-long-test-secret-with-at-least-32-bytes";

  @Test
  void rejectsSpoofableAccountHeaderWithoutBearerToken() throws Exception {
    AccountRepository accounts = mock(AccountRepository.class);
    BearerTokenAuthenticationFilter filter =
        new BearerTokenAuthenticationFilter(tokenService(), accounts);
    MockHttpServletRequest request = request();
    request.addHeader("X-Account-Id", "11111111-1111-1111-1111-111111111111");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, new MockFilterChain());

    assertEquals(401, response.getStatus());
  }

  @Test
  void attachesVerifiedCallerOnlyWhenTokenRoleMatchesStoredAccount() throws Exception {
    AccountRepository accounts = mock(AccountRepository.class);
    AccountHolder account =
        AccountHolder.registerCustomer("Sara", "+201001234567", null, "password-hash");
    when(accounts.findById(account.getId())).thenReturn(Optional.of(account));
    AccessTokenService tokens = tokenService();
    MockHttpServletRequest request = request();
    request.addHeader("Authorization", "Bearer " + tokens.issue(account).value());
    MockHttpServletResponse response = new MockHttpServletResponse();
    MockFilterChain chain = new MockFilterChain();

    new BearerTokenAuthenticationFilter(tokens, accounts).doFilter(request, response, chain);

    assertEquals(200, response.getStatus());
    assertInstanceOf(
        AuthenticatedCaller.class,
        request.getAttribute(BearerTokenAuthenticationFilter.CALLER_ATTRIBUTE));
    assertEquals(account.getId(),
        ((AuthenticatedCaller) request.getAttribute(
            BearerTokenAuthenticationFilter.CALLER_ATTRIBUTE)).accountId());
  }

  private static MockHttpServletRequest request() {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setMethod("GET");
    request.setServletPath("/api/payments");
    return request;
  }

  private static AccessTokenService tokenService() {
    return new AccessTokenService(
        SECRET,
        Duration.ofMinutes(30),
        Clock.fixed(Instant.parse("2025-01-01T00:00:00Z"), ZoneOffset.UTC));
  }
}
