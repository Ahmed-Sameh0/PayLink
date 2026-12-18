package com.paylink.integration.infrastructure.aquaco;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

class AquaCoAdapterTest {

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
  void parsesXmlInquiryResponse() {
    server.createContext("/aquaco/inquiry", ex -> respondXml(ex,
        "<InquiryResponse><ResultCode>0</ResultCode><ResultMessage>OK</ResultMessage>"
            + "<AccountNo>5551234</AccountNo><BillAmount>200.00</BillAmount></InquiryResponse>"));
    AquaCoAdapter adapter =
        new AquaCoAdapter(baseUrl, new BillerHttpClient(Duration.ofSeconds(2)));

    BillInquiryResult result = adapter.inquireBill("5551234");

    assertTrue(result.found());
    assertEquals(new Money(new BigDecimal("200.00"), "EGP"), result.amountDue());
  }

  @Test
  void confirmsPaymentOnResultCodeZero() {
    AtomicReference<String> receivedBody = new AtomicReference<>();
    server.createContext("/aquaco/payment", ex -> {
      receivedBody.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
      respondXmlAlreadyRead(ex,
          "<PaymentResponse><ResultCode>0</ResultCode>"
              + "<ResultMessage>OK</ResultMessage></PaymentResponse>");
    });
    AquaCoAdapter adapter =
        new AquaCoAdapter(baseUrl, new BillerHttpClient(Duration.ofSeconds(2)));

    BillerPaymentResponse response = adapter.submitPayment(new BillerPaymentRequest(
        "AQUACO", "AQ&1", "5551234", new Money(new BigDecimal("200.00"), "EGP"), null));

    assertEquals(BillerPaymentOutcome.CONFIRMED, response.outcome());
    assertTrue(receivedBody.get().contains("AQ&amp;1"));
  }

  @Test
  void rejectsPaymentOnErrorCodes102And105() {
    server.createContext("/aquaco/payment", ex -> respondXml(ex,
        "<PaymentResponse><ResultCode>102</ResultCode>"
            + "<ResultMessage>AMOUNT_EXCEEDS_BILL</ResultMessage></PaymentResponse>"));
    AquaCoAdapter adapter =
        new AquaCoAdapter(baseUrl, new BillerHttpClient(Duration.ofSeconds(2)));

    BillerPaymentResponse response = adapter.submitPayment(new BillerPaymentRequest(
        "AQUACO", "AQ-2", "5551234", new Money(new BigDecimal("500.00"), "EGP"), null));

    assertEquals(BillerPaymentOutcome.REJECTED, response.outcome());
    assertEquals("102", response.errorCode());
    assertEquals("AMOUNT_EXCEEDS_BILL", response.message());
  }

  @Test
  void returnsUnknownOnSystemError999() {
    server.createContext("/aquaco/payment", ex -> respondXml(ex,
        "<PaymentResponse><ResultCode>999</ResultCode>"
            + "<ResultMessage>SYSTEM_ERROR</ResultMessage></PaymentResponse>"));
    AquaCoAdapter adapter =
        new AquaCoAdapter(baseUrl, new BillerHttpClient(Duration.ofSeconds(2)));

    BillerPaymentResponse response = adapter.submitPayment(new BillerPaymentRequest(
        "AQUACO", "AQ-3", "5551234", new Money(new BigDecimal("100.00"), "EGP"), null));

    assertEquals(BillerPaymentOutcome.UNKNOWN, response.outcome());
  }

  @Test
  void mapsStatusCodesForRequery() {
    AtomicReference<String> code = new AtomicReference<>("0");
    server.createContext("/aquaco/status", ex -> respondXml(ex,
        "<StatusResponse><ResultCode>" + code.get() + "</ResultCode>"
            + "<ResultMessage>MSG</ResultMessage></StatusResponse>"));
    AquaCoAdapter adapter =
        new AquaCoAdapter(baseUrl, new BillerHttpClient(Duration.ofSeconds(2)));

    assertEquals(BillerQueryResult.SUCCESS, adapter.queryPaymentStatus("AQ-1"));
    code.set("105");
    assertEquals(BillerQueryResult.FAILED, adapter.queryPaymentStatus("AQ-2"));
    code.set("404");
    assertEquals(BillerQueryResult.UNKNOWN, adapter.queryPaymentStatus("AQ-3"));
  }

  private static void respondXml(HttpExchange ex, String body) throws IOException {
    ex.getRequestBody().readAllBytes();
    respondXmlAlreadyRead(ex, body);
  }

  private static void respondXmlAlreadyRead(HttpExchange ex, String body) throws IOException {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    ex.getResponseHeaders().set("Content-Type", "application/xml");
    ex.sendResponseHeaders(200, bytes.length);
    ex.getResponseBody().write(bytes);
    ex.close();
  }
}