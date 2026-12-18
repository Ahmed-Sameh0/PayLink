package com.paylink.integration.infrastructure.electroco;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.paylink.integration.application.BillerAdapter;
import com.paylink.integration.domain.BillInquiryResult;
import com.paylink.integration.domain.BillerPaymentRequest;
import com.paylink.integration.domain.BillerPaymentResponse;
import com.paylink.integration.infrastructure.http.BillerHttpClient;
import com.paylink.integration.infrastructure.http.BillerHttpClient.SimpleHttpResponse;
import com.paylink.payment.application.payment.BillerQueryResult;
import com.paylink.shared.domain.Money;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** ElectroCo electricity biller adapter speaking REST/JSON API v1 (amounts in EGP). */
public class ElectroCoAdapter implements BillerAdapter {

  public static final String BILLER_CODE = "ELECTROCO";

  private final String baseUrl;
  private final BillerHttpClient httpClient;
  private final ObjectMapper objectMapper;

  /** Creates an ElectroCo v1 adapter targeting the given base URL. */
  public ElectroCoAdapter(String baseUrl, BillerHttpClient httpClient) {
    if (baseUrl == null || baseUrl.isBlank()) {
      throw new IllegalArgumentException("baseUrl must not be blank");
    }
    this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    this.httpClient = Objects.requireNonNull(httpClient, "httpClient must not be null");
    this.objectMapper = new ObjectMapper()
        .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
  }

  @Override
  public String billerCode() {
    return BILLER_CODE;
  }

  @Override
  public BillInquiryResult inquireBill(String customerReference) {
    String url = baseUrl + "/api/v1/bills/" + encode(customerReference);
    try {
      SimpleHttpResponse response = httpClient.get(url);
      JsonNode root = readJson(response.body());
      if (response.statusCode() == 200 && root != null && root.has("amountDue")) {
        BigDecimal amount = root.get("amountDue").decimalValue();
        String currency = root.path("currency").asText("EGP");
        return BillInquiryResult.found(BILLER_CODE, customerReference, new Money(amount, currency));
      }
      if (response.statusCode() == 404) {
        String code = root == null ? "METER_NOT_FOUND" : root.path("error").asText("NOT_FOUND");
        return BillInquiryResult.notFound(BILLER_CODE, customerReference, code, "Meter not found");
      }
      return BillInquiryResult.notFound(
          BILLER_CODE, customerReference, "HTTP_" + response.statusCode(), "Inquiry failed");
    } catch (HttpTimeoutException ex) {
      return BillInquiryResult.notFound(
          BILLER_CODE, customerReference, "TIMEOUT", "ElectroCo inquiry timed out");
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      return BillInquiryResult.notFound(
          BILLER_CODE, customerReference, "INTERRUPTED", "ElectroCo inquiry interrupted");
    } catch (IOException ex) {
      return BillInquiryResult.notFound(
          BILLER_CODE, customerReference, "IO_ERROR", ex.getMessage());
    }
  }

  @Override
  public BillerPaymentResponse submitPayment(BillerPaymentRequest request) {
    Objects.requireNonNull(request, "request must not be null");
    String url = baseUrl + "/api/v1/payments";
    ObjectNode payload = objectMapper.createObjectNode();
    payload.put("paymentReference", request.paymentReference());
    payload.put("meterNumber", request.customerReference());
    payload.put("amount", request.amount().getAmount().setScale(2, RoundingMode.HALF_UP));

    try {
      SimpleHttpResponse response =
          httpClient.post(url, "application/json", objectMapper.writeValueAsString(payload));
      JsonNode root = readJson(response.body());
      if (response.statusCode() == 200 && root != null) {
        String status = root.path("status").asText("");
        if ("PAID".equalsIgnoreCase(status)) {
          return BillerPaymentResponse.confirmed(root.path("billerTransactionId").asText(null));
        }
        if ("REJECTED".equalsIgnoreCase(status)) {
          return BillerPaymentResponse.rejected(
              root.path("errorCode").asText("REJECTED"),
              root.path("message").asText("Payment rejected by ElectroCo"));
        }
        return BillerPaymentResponse.unknown("UNEXPECTED_STATUS", response.body());
      }
      if (response.statusCode() == 422) {
        String code = root == null ? "REJECTED" : root.path("errorCode").asText("REJECTED");
        String message = root == null
            ? "Payment rejected by ElectroCo"
            : root.path("message").asText("Payment rejected by ElectroCo");
        return BillerPaymentResponse.rejected(code, message);
      }
      if (response.statusCode() == 400) {
        String code = root == null ? "BAD_REQUEST" : root.path("error").asText("BAD_REQUEST");
        return BillerPaymentResponse.rejected(code, "Invalid ElectroCo payment request");
      }
      return BillerPaymentResponse.unknown(
          "HTTP_" + response.statusCode(), "Unconfirmed response from ElectroCo");
    } catch (HttpTimeoutException ex) {
      return BillerPaymentResponse.unknown("TIMEOUT", "ElectroCo request timed out");
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      return BillerPaymentResponse.unknown("INTERRUPTED", "ElectroCo request interrupted");
    } catch (IOException ex) {
      return BillerPaymentResponse.unknown("IO_ERROR", ex.getMessage());
    }
  }

  @Override
  public BillerQueryResult queryPaymentStatus(String paymentReference) {
    String url = baseUrl + "/api/v1/payments/" + encode(paymentReference);
    try {
      SimpleHttpResponse response = httpClient.get(url);
      if (response.statusCode() != 200) {
        return BillerQueryResult.UNKNOWN;
      }
      JsonNode root = readJson(response.body());
      if (root == null) {
        return BillerQueryResult.UNKNOWN;
      }
      return switch (root.path("status").asText("").toUpperCase()) {
        case "PAID" -> BillerQueryResult.SUCCESS;
        case "FAILED" -> BillerQueryResult.FAILED;
        default -> BillerQueryResult.UNKNOWN;
      };
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      return BillerQueryResult.UNKNOWN;
    } catch (IOException ex) {
      return BillerQueryResult.UNKNOWN;
    }
  }

  private JsonNode readJson(String body) {
    if (body == null || body.isBlank()) {
      return null;
    }
    try {
      return objectMapper.readTree(body);
    } catch (IOException ex) {
      return null;
    }
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }
}