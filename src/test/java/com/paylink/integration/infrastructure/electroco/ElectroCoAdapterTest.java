package com.paylink.integration.infrastructure.electroco;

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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ElectroCoAdapterTest {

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
  void inquiresBillWithExactDecimalAmount() {
    server.createContext("/api/v1/bills/", ex ->
        respondJson(ex, 200, "{\"meterNumber\":\"12345678\",\"amountDue\":350.00,\"currency\":\"EGP\"}"));
    ElectroCoAdapter adapter =
        new ElectroCoAdapter(baseUrl, new BillerHttpClient(Duration.ofSeconds(2)));

    BillInquiryResult result = adapter.inquireBill("12345678");

    assertTrue(result.found());
    assertEquals(new Money(new BigDecimal("350.00"), "EGP"), result.amountDue());
  }

  @Test
  void returnsNotFoundOn404Inquiry() {
    server.createContext("/api/v1/bills/", ex ->
        respondJson(ex, 404, "{\"error\":\"METER_NOT_FOUND\"}"));
    ElectroCoAdapter adapter =
        new ElectroCoAdapter(baseUrl, new BillerHttpClient(Duration.ofSeconds(2)));

    BillInquiryResult result = adapter.inquireBill("999");

    assertFalse(result.found());
    assertEquals("METER_NOT_FOUND", result.errorCode());
  }

  @Test
  void confirmsPaymentOn200Paid() {
    server.createContext("/api/v1/payments", ex ->
        respondJson(ex, 200, "{\"status\":\"PAID\",\"billerTransactionId\":\"EC-R1\"}"));
    ElectroCoAdapter adapter =
        new ElectroCoAdapter(baseUrl, new BillerHttpClient(Duration.ofSeconds(2)));

    BillerPaymentResponse response = adapter.submitPayment(new BillerPaymentRequest(
        "ELECTROCO", "R1", "12345678", new Money(new BigDecimal("350.00"), "EGP"), null));

    assertEquals(BillerPaymentOutcome.CONFIRMED, response.outcome());
    assertEquals("EC-R1", response.billerTransactionId());
  }

  @Test
  void rejectsPaymentOn422SuspendedAccount() {
    server.createContext("/api/v1/payments", ex -> respondJson(ex, 422,
        "{\"status\":\"REJECTED\",\"errorCode\":\"ACCOUNT_SUSPENDED\","
            + "\"message\":\"Meter account is suspended\"}"));
    ElectroCoAdapter adapter =
        new ElectroCoAdapter(baseUrl, new BillerHttpClient(Duration.ofSeconds(2)));

    BillerPaymentResponse response = adapter.submitPayment(new BillerPaymentRequest(
        "ELECTROCO", "R2", "12345678", new Money(new BigDecimal("350.00"), "EGP"), null));

    assertEquals(BillerPaymentOutcome.REJECTED, response.outcome());
    assertEquals("ACCOUNT_SUSPENDED", response.errorCode());
  }

  @Test
  void returnsUnknownOnTimeoutSoFundsStayHeld() {
    server.createContext("/api/v1/payments", ex -> {
      try {
        Thread.sleep(600);
      } catch (InterruptedException ignored) {
        Thread.currentThread().interrupt();
      }
      respondJson(ex, 200, "{\"status\":\"PAID\",\"billerTransactionId\":\"EC-R3\"}");
    });
    ElectroCoAdapter adapter =
        new ElectroCoAdapter(baseUrl, new BillerHttpClient(Duration.ofMillis(200)));

    BillerPaymentResponse response = adapter.submitPayment(new BillerPaymentRequest(
        "ELECTROCO", "R3", "12345678", new Money(new BigDecimal("350.00"), "EGP"), null));

    assertEquals(BillerPaymentOutcome.UNKNOWN, response.outcome());
    assertEquals("TIMEOUT", response.errorCode());
  }

  @Test
  void mapsQueryStatusesCorrectly() {
    server.createContext("/api/v1/payments/R-OK", ex ->
        respondJson(ex, 200, "{\"status\":\"PAID\"}"));
    server.createContext("/api/v1/payments/R-FAIL", ex ->
        respondJson(ex, 200, "{\"status\":\"FAILED\"}"));
    server.createContext("/api/v1/payments/R-MISS", ex ->
        respondJson(ex, 200, "{\"status\":\"NOT_FOUND\"}"));
    ElectroCoAdapter adapter =
        new ElectroCoAdapter(baseUrl, new BillerHttpClient(Duration.ofSeconds(2)));

    assertEquals(BillerQueryResult.SUCCESS, adapter.queryPaymentStatus("R-OK"));
    assertEquals(BillerQueryResult.FAILED, adapter.queryPaymentStatus("R-FAIL"));
    assertEquals(BillerQueryResult.UNKNOWN, adapter.queryPaymentStatus("R-MISS"));
  }

  private static void respondJson(HttpExchange ex, int status, String body) throws IOException {
    ex.getRequestBody().readAllBytes();
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    ex.getResponseHeaders().set("Content-Type", "application/json");
    ex.sendResponseHeaders(status, bytes.length);
    ex.getResponseBody().write(bytes);
    ex.close();
  }
}