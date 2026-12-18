package com.paylink.integration.infrastructure.topupnet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.integration.domain.BillInquiryResult;
import com.paylink.integration.domain.BillerPaymentOutcome;
import com.paylink.integration.domain.BillerPaymentRequest;
import com.paylink.integration.domain.BillerPaymentResponse;
import com.paylink.integration.infrastructure.http.BillerHttpClient;
import com.paylink.payment.application.payment.BillerQueryResult;
import com.paylink.shared.domain.Money;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TopUpNetAdapterTest {

  private HttpServer server;
  private String baseUrl;

  @BeforeEach
  void setUp() throws IOException {
    server = HttpServer.create(new InetSocketAddress(0), 0);
    server.start();
    baseUrl = "http://localhost:" + server.getAddress().getPort();
  }

  @AfterEach
  void tearDown() {
    server.stop(0);
  }

  @Test
  void inquiryReportsNotSupported() {
    TopUpNetAdapter adapter = new TopUpNetAdapter(
        baseUrl, "http://app:8080/api/callbacks/topupnet",
        new BillerHttpClient(Duration.ofSeconds(2)));

    BillInquiryResult result = adapter.inquireBill("01012345678");

    assertFalse(result.found());
    assertEquals("NOT_SUPPORTED", result.errorCode());
  }

  @Test
  void submitReturnsAcceptedAndSendsDefaultCallbackUrl() {
    AtomicReference<String> receivedBody = new AtomicReference<>();
    server.createContext("/api/topups", ex -> {
      receivedBody.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
      respondJsonAlreadyRead(ex, 202, "{\"status\":\"ACCEPTED\"}");
    });
    TopUpNetAdapter adapter = new TopUpNetAdapter(
        baseUrl, "http://app:8080/api/callbacks/topupnet",
        new BillerHttpClient(Duration.ofSeconds(2)));

    BillerPaymentResponse response = adapter.submitPayment(new BillerPaymentRequest(
        "TOPUPNET", "T1", "01012345678", new Money(new BigDecimal("50.00"), "EGP"), null));

    assertEquals(BillerPaymentOutcome.ACCEPTED, response.outcome());
    assertTrue(receivedBody.get().contains("http://app:8080/api/callbacks/topupnet"));
  }

  @Test
  void submitReturnsUnknownOn500() {
    server.createContext("/api/topups", ex ->
        respondJson(ex, 500, "{\"error\":\"INTERNAL_ERROR\"}"));
    TopUpNetAdapter adapter = new TopUpNetAdapter(
        baseUrl, "http://app:8080/api/callbacks/topupnet",
        new BillerHttpClient(Duration.ofSeconds(2)));

    BillerPaymentResponse response = adapter.submitPayment(new BillerPaymentRequest(
        "TOPUPNET", "T2", "01012345678", new Money(new BigDecimal("50.00"), "EGP"), null));

    assertEquals(BillerPaymentOutcome.UNKNOWN, response.outcome());
  }

  @Test
  void mapsQueryStatusesCorrectly() {
    server.createContext("/api/topups/T-OK", ex ->
        respondJson(ex, 200, "{\"status\":\"SUCCESS\"}"));
    server.createContext("/api/topups/T-FAIL", ex ->
        respondJson(ex, 200, "{\"status\":\"FAILED\"}"));
    server.createContext("/api/topups/T-PEND", ex ->
        respondJson(ex, 200, "{\"status\":\"PENDING\"}"));
    TopUpNetAdapter adapter = new TopUpNetAdapter(
        baseUrl, "http://app:8080/api/callbacks/topupnet",
        new BillerHttpClient(Duration.ofSeconds(2)));

    assertEquals(BillerQueryResult.SUCCESS, adapter.queryPaymentStatus("T-OK"));
    assertEquals(BillerQueryResult.FAILED, adapter.queryPaymentStatus("T-FAIL"));
    assertEquals(BillerQueryResult.UNKNOWN, adapter.queryPaymentStatus("T-PEND"));
  }

  private static void respondJson(HttpExchange ex, int status, String body) throws IOException {
    ex.getRequestBody().readAllBytes();
    respondJsonAlreadyRead(ex, status, body);
  }

  private static void respondJsonAlreadyRead(HttpExchange ex, int status, String body)
      throws IOException {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    ex.getResponseHeaders().set("Content-Type", "application/json");
    ex.sendResponseHeaders(status, bytes.length);
    ex.getResponseBody().write(bytes);
    ex.close();
  }
}