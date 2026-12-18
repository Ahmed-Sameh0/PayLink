package com.paylink.integration.infrastructure.config;

import com.paylink.integration.application.BillerAdapter;
import com.paylink.integration.application.BillerAdapterFactory;
import com.paylink.integration.application.RoutingBillerGatewayAdapter;
import com.paylink.integration.infrastructure.aquaco.AquaCoAdapter;
import com.paylink.integration.infrastructure.electroco.ElectroCoAdapter;
import com.paylink.integration.infrastructure.electroco.ElectroCoV2Adapter;
import com.paylink.integration.infrastructure.electroco.ElectroCoV2Signer;
import com.paylink.integration.infrastructure.http.BillerHttpClient;
import com.paylink.integration.infrastructure.topupnet.TopUpNetAdapter;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires biller adapters, factory, and gateway port from configuration properties. */
@Configuration
public class BillerIntegrationConfig {

  /** Creates the shared HTTP client with the configured live-biller timeout. */
  @Bean
  public BillerHttpClient billerHttpClient(
      @Value("${paylink.billers.timeout-ms:10000}") long timeoutMs) {
    return new BillerHttpClient(Duration.ofMillis(timeoutMs));
  }

  /** Creates the ElectroCo adapter supporting v1 (default) or v2 via configuration. */
  @Bean
  public BillerAdapter electroCoAdapter(
      @Value("${paylink.billers.electroco.url:http://localhost:9001}") String baseUrl,
      @Value("${paylink.billers.electroco.api-version:v1}") String apiVersion,
      @Value("${paylink.billers.electroco.signing-secret:dev-electroco-v2-secret}")
          String signingSecret,
      @Value("${paylink.billers.timeout-ms:10000}") long timeoutMs,
      BillerHttpClient httpClient) {
    if ("v2".equalsIgnoreCase(apiVersion)) {
      return new ElectroCoV2Adapter(
          baseUrl,
          new ElectroCoV2Signer(signingSecret),
          Duration.ofMillis(timeoutMs),
          Clock.systemUTC());
    }
    return new ElectroCoAdapter(baseUrl, httpClient);
  }

  /** Creates the AquaCo SOAP-style XML adapter. */
  @Bean
  public AquaCoAdapter aquaCoAdapter(
      @Value("${paylink.billers.aquaco.url:http://localhost:9002}") String baseUrl,
      BillerHttpClient httpClient) {
    return new AquaCoAdapter(baseUrl, httpClient);
  }

  /** Creates the TopUpNet asynchronous REST/JSON adapter. */
  @Bean
  public TopUpNetAdapter topUpNetAdapter(
      @Value("${paylink.billers.topupnet.url:http://localhost:9003}") String baseUrl,
      @Value("${paylink.billers.topupnet.callback-url:http://app:8080/api/callbacks/topupnet}")
          String callbackUrl,
      BillerHttpClient httpClient) {
    return new TopUpNetAdapter(baseUrl, callbackUrl, httpClient);
  }

  /** Registers all configured biller adapters inside the factory. */
  @Bean
  public BillerAdapterFactory billerAdapterFactory(
      @Qualifier("electroCoAdapter") BillerAdapter electroCoAdapter,
      AquaCoAdapter aquaCoAdapter,
      TopUpNetAdapter topUpNetAdapter) {
    return new BillerAdapterFactory(List.of(electroCoAdapter, aquaCoAdapter, topUpNetAdapter));
  }

  /** Exposes the multi-biller routing adapter as the payment module's BillerGatewayPort. */
  @Bean
  public RoutingBillerGatewayAdapter routingBillerGatewayAdapter(
      BillerAdapterFactory billerAdapterFactory) {
    return new RoutingBillerGatewayAdapter(billerAdapterFactory);
  }
}