package com.paylink.accounts.infrastructure.security;

import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.shared.security.AuthenticatedCaller;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class BearerTokenAuthenticationFilter extends OncePerRequestFilter {

  public static final String CALLER_ATTRIBUTE = "authenticatedCaller";

  private final AccessTokenService tokens;
  private final AccountRepository accounts;

  public BearerTokenAuthenticationFilter(AccessTokenService tokens, AccountRepository accounts) {
    this.tokens = tokens;
    this.accounts = accounts;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getServletPath();
    return "OPTIONS".equalsIgnoreCase(request.getMethod())
        || "/api/accounts/customers".equals(path)
        || "/api/accounts/login".equals(path)
        || path.startsWith("/api/callbacks/topupnet")
        || path.startsWith("/actuator/health")
        || path.startsWith("/swagger-ui")
        || path.startsWith("/v3/api-docs");
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String authorization = request.getHeader("Authorization");
    if (authorization == null || !authorization.startsWith("Bearer ")) {
      unauthorized(response);
      return;
    }
    try {
      AuthenticatedCaller caller = tokens.verify(authorization.substring("Bearer ".length()));
      var account = accounts.findById(caller.accountId()).orElse(null);
      if (account == null || account.getRole() != caller.role()) {
        unauthorized(response);
        return;
      }
      request.setAttribute(CALLER_ATTRIBUTE, caller);
      chain.doFilter(request, response);
    } catch (AccessTokenService.InvalidAccessTokenException e) {
      unauthorized(response);
    }
  }

  private static void unauthorized(HttpServletResponse response) throws IOException {
    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    response.setHeader("WWW-Authenticate", "Bearer");
    response.setContentType("application/json");
    response.getWriter().write("{\"error\":\"Authentication required\"}");
  }
}
