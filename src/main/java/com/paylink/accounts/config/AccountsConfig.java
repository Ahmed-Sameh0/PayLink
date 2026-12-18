package com.paylink.accounts.config;

import com.paylink.accounts.application.AccountAdministration;
import com.paylink.accounts.application.AccountQueries;
import com.paylink.accounts.application.AuthenticateAccount;
import com.paylink.accounts.application.BootstrapAdministrator;
import com.paylink.accounts.application.GetWalletOverview;
import com.paylink.accounts.application.PaymentAccountBlockAdapter;
import com.paylink.accounts.application.PaymentAccountVerificationAdapter;
import com.paylink.accounts.application.PaymentWalletAdapter;
import com.paylink.accounts.application.RegisterAccount;
import com.paylink.accounts.application.TopUpWallet;
import com.paylink.accounts.application.WalletService;
import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.application.ports.CardGatewayPort;
import com.paylink.accounts.application.ports.FundsHoldRepository;
import com.paylink.accounts.application.ports.LedgerRepository;
import com.paylink.accounts.application.ports.PasswordHasher;
import com.paylink.accounts.application.ports.TopUpRepository;
import com.paylink.accounts.application.ports.UnitOfWork;
import com.paylink.accounts.application.ports.WalletRepository;
import com.paylink.accounts.infrastructure.SimulatedCardGateway;
import com.paylink.accounts.infrastructure.security.AccessTokenService;
import com.paylink.accounts.infrastructure.SpringUnitOfWork;
import com.paylink.accounts.infrastructure.security.Pbkdf2PasswordHasher;
import com.paylink.fraud.application.ports.AccountBlockPort;
import com.paylink.fraud.application.ports.AccountVerificationPort;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.shared.audit.AuditLogPort;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.ApplicationRunner;
import org.springframework.transaction.PlatformTransactionManager;

/** Wires the plain Accounts & Wallet classes into Spring. The domain/application code stays Spring-free. */
@Configuration
public class AccountsConfig {

  @Bean
  @ConditionalOnMissingBean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  UnitOfWork accountsUnitOfWork(PlatformTransactionManager transactionManager) {
    return new SpringUnitOfWork(transactionManager);
  }

  @Bean
  PasswordHasher passwordHasher() {
    return new Pbkdf2PasswordHasher();
  }

  @Bean
  CardGatewayPort cardGateway() {
    return new SimulatedCardGateway();
  }

  @Bean
  RegisterAccount registerAccount(
      AccountRepository accounts,
      WalletRepository wallets,
      PasswordHasher hasher,
      AuditLogPort audit,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new RegisterAccount(accounts, wallets, hasher, audit, unitOfWork, clock);
  }

  @Bean
  AuthenticateAccount authenticateAccount(AccountRepository accounts, PasswordHasher hasher) {
    return new AuthenticateAccount(accounts, hasher);
  }

  @Bean
  ApplicationRunner bootstrapAdministrator(
      AccountRepository accounts,
      PasswordHasher hasher,
      AuditLogPort audit,
      UnitOfWork unitOfWork,
      Clock clock,
      @Value("${paylink.security.bootstrap-admin.phone:}") String phone,
      @Value("${paylink.security.bootstrap-admin.name:PayLink Administrator}") String name,
      @Value("${paylink.security.bootstrap-admin.password:}") String password) {
    BootstrapAdministrator bootstrap =
        new BootstrapAdministrator(accounts, hasher, audit, unitOfWork, clock);
    return args -> {
      if (phone != null && !phone.isBlank()) {
        bootstrap.execute(name, phone, password);
      }
    };
  }

  @Bean
  AccessTokenService accessTokenService(
      @Value("${paylink.security.token-secret}") String secret,
      @Value("${paylink.security.token-lifetime:PT30M}") Duration lifetime,
      Clock clock) {
    return new AccessTokenService(secret, lifetime, clock);
  }

  @Bean
  AccountAdministration accountAdministration(
      AccountRepository accounts, AuditLogPort audit, Clock clock, UnitOfWork unitOfWork) {
    return new AccountAdministration(accounts, audit, clock, unitOfWork);
  }

  @Bean
  AccountQueries accountQueries(AccountRepository accounts, Clock clock) {
    return new AccountQueries(accounts, clock);
  }

  @Bean
  GetWalletOverview getWalletOverview(
      AccountRepository accounts, WalletRepository wallets, LedgerRepository ledger) {
    return new GetWalletOverview(accounts, wallets, ledger);
  }

  @Bean
  TopUpWallet topUpWallet(
      AccountRepository accounts,
      WalletRepository wallets,
      TopUpRepository topUps,
      CardGatewayPort cardGateway,
      AuditLogPort audit,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new TopUpWallet(accounts, wallets, topUps, cardGateway, audit, unitOfWork, clock);
  }

  /** The money operations other modules call: hold, release, capture, refund credit, commission. */
  @Bean
  WalletService walletService(
      WalletRepository wallets,
      FundsHoldRepository holds,
      LedgerRepository ledger,
      AuditLogPort audit,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new WalletService(wallets, holds, ledger, audit, unitOfWork, clock);
  }

  /** Satisfies the WalletPort that Payment Processing (Person B) already depends on. */
  @Bean
  WalletPort paymentWalletPort(WalletService walletService) {
    return new PaymentWalletAdapter(walletService);
  }

  @Bean
  AccountBlockPort paymentAccountBlockPort(
      AccountRepository accounts, AuditLogPort audit, Clock clock) {
    return new PaymentAccountBlockAdapter(accounts, audit, clock);
  }

  @Bean
  AccountVerificationPort paymentAccountVerificationPort(AccountRepository accounts) {
    return new PaymentAccountVerificationAdapter(accounts);
  }
}
