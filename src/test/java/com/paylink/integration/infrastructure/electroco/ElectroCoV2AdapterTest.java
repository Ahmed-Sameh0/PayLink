package com.paylink.integration.infrastructure.electroco;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.integration.domain.BillInquiryResult;
import com.paylink.integration.domain.BillerPaymentOutcome;
import com.paylink.integration.domain.BillerPaymentRequest;
import com.paylink.integration.domain.BillerPaymentResponse;
import com.paylink.payment.application.payment.BillerQueryResult;
import com.paylink.shared.domain.Money;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ElectroCoV2AdapterTest {

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-12-18T15:00:00Z"), ZoneOffset.UTC);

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
  void convertsPiastersToPoundsOnInquiryAndSignsRequest() {
    AtomicReference<String> tsHeader = new AtomicReference<>();
    AtomicReference<String> sigHeader = new AtomicReference<>();
    server.createContext("/api/v2/meters/", ex -> {
      tsHeader.set(ex.getRequestHeaders().getFirst("X-Timestamp"));
      sigHeader.set(ex.getRequestHeaders().getFirst("X-Signature"));
      respondJson(ex, 200, "{\"amountPiasters\":35000,\"currencyCode\":\"EGP\"}");
    });

    ElectroCoV2Signer signer = new ElectroCoV2Signer("secret-key");
    ElectroCoV2Adapter adapter =
        new ElectroCoV2Adapter(baseUrl, signer, Duration.ofSeconds(2), FIXED_CLOCK);

    BillInquiryResult result = adapter.inquireBill("12345678");

    assertTrue(result.found());
    assertEquals(new Money(new BigDecimal("350.00"), "EGP"), result.amountDue());
    assertNotNull(tsHeader.get());
    assertEquals(
        signer.sign(tsHeader.get(), "GET:/api/v2/meters/12345678/bill"),
        sigHeader.get());
  }

  @Test
  void sendsPiastersAndV2FieldsWithSignatureOnPayment() {
    AtomicReference<String> bodyRef = new AtomicReference<>();
    AtomicReference<String> tsRef = new AtomicReference<>();
    AtomicReference<String> sigRef = new AtomicReference<>();
    server.createContext("/api/v2/payments", ex -> {
      tsRef.set(ex.getRequestHeaders().getFirst("X-Timestamp"));
      sigRef.set(ex.getRequestHeaders().getFirst("X-Signature"));
      String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
      bodyRef.set(body);
      respondJsonAlreadyRead(ex, 200, "{\"paymentState\":\"SETTLED\",\"providerTxnId\":\"V2-1\"}");
    });

    ElectroCoV2Signer signer = new ElectroCoV2Signer("secret-key");
    ElectroCoV2Adapter adapter =
        new ElectroCoV2Adapter(baseUrl, signer, Duration.ofSeconds(2), FIXED_CLOCK);

    BillerPaymentResponse response = adapter.submitPayment(new BillerPaymentRequest(
        "ELECTROCO", "R-V2", "12345678", new Money(new BigDecimal("352.50"), "EGP"), null));

    assertEquals(BillerPaymentOutcome.CONFIRMED, response.outcome());
    assertEquals("V2-1", response.billerTransactionId());
    assertTrue(bodyRef.get().contains("\"externalRef\":\"R-V2\""));
    assertTrue(bodyRef.get().contains("\"meterId\":\"12345678\""));
    assertTrue(bodyRef.get().contains("\"amountPiasters\":35250"));
    assertEquals(signer.sign(tsRef.get(), bodyRef.get()), sigRef.get());
  }

  @Test
  void handlesDeclinedResponseInV2() {
    server.createContext("/api/v2/payments", ex -> respondJson(ex, 422,
        "{\"paymentState\":\"DECLINED\",\"reasonCode\":\"METER_LOCKED\","
            + "\"reasonMessage\":\"Locked\"}"));
    ElectroCoV2Adapter adapter = new ElectroCoV2Adapter(
        baseUrl, new ElectroCoV2Signer("secret-key"), Duration.ofSeconds(2), FIXED_CLOCK);

    BillerPaymentResponse response = adapter.submitPayment(new BillerPaymentRequest(
        "ELECTROCO", "R-V2-FAIL", "12345678", new Money(new BigDecimal("100.00"), "EGP"), null));

    assertEquals(BillerPaymentOutcome.REJECTED, response.outcome());
    assertEquals("METER_LOCKED", response.errorCode());
  }

  @Test
  void mapsV2QueryStatusesCorrectly() {
    server.createContext("/api/v2/payments/R-OK/status", ex ->
        respondJson(ex, 200, "{\"paymentState\":\"SETTLED\"}"));
    server.createContext("/api/v2/payments/R-FAIL/status", ex ->
        respondJson(ex, 200, "{\"paymentState\":\"DECLINED\"}"));
    server.createContext("/api/v2/payments/R-MISS/status", ex ->
        respondJson(ex, 404, "{\"reasonCode\":\"NOT_FOUND\"}"));
    ElectroCoV2Adapter adapter = new ElectroCoV2Adapter(
        baseUrl, new ElectroCoV2Signer("secret-key"), Duration.ofSeconds(2), FIXED_CLOCK);

    assertEquals(BillerQueryResult.SUCCESS, adapter.queryPaymentStatus("R-OK"));
    assertEquals(BillerQueryResult.FAILED, adapter.queryPaymentStatus("R-FAIL"));
    assertEquals(BillerQueryResult.UNKNOWN, adapter.queryPaymentStatus("R-MISS"));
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