package com.paylink.integration.infrastructure.electroco;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.paylink.integration.application.BillerAdapter;
import com.paylink.integration.domain.BillInquiryResult;
import com.paylink.integration.domain.BillerPaymentRequest;
import com.paylink.integration.domain.BillerPaymentResponse;
import com.paylink.integration.infrastructure.http.BillerHttpClient.SimpleHttpResponse;
import com.paylink.payment.application.payment.BillerQueryResult;
import com.paylink.shared.domain.Money;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;

/** ElectroCo API v2 adapter: renamed fields, amounts in piasters, and signed requests. */
public class ElectroCoV2Adapter implements BillerAdapter {

  public static final String BILLER_CODE = "ELECTROCO";
  private static final BigDecimal PIASTERS_FACTOR = BigDecimal.valueOf(100);

  private final String baseUrl;
  private final ElectroCoV2Signer signer;
  private final Duration timeout;
  private final Clock clock;
  private final HttpClient httpClient;
  private final ObjectMapper objectMapper;

  /** Creates an ElectroCo v2 adapter with signing and timeout settings. */
  public ElectroCoV2Adapter(
      String baseUrl,
      ElectroCoV2Signer signer,
      Duration timeout,
      Clock clock) {
    if (baseUrl == null || baseUrl.isBlank()) {
      throw new IllegalArgumentException("baseUrl must not be blank");
    }
    this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    this.signer = Objects.requireNonNull(signer, "signer must not be null");
    this.timeout = Objects.requireNonNull(timeout, "timeout must not be null");
    if (timeout.isZero() || timeout.isNegative()) {
      throw new IllegalArgumentException("timeout must be positive");
    }
    this.clock = Objects.requireNonNull(clock, "clock must not be null");
    this.httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
    this.objectMapper = new ObjectMapper()
        .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
  }

  @Override
  public String billerCode() {
    return BILLER_CODE;
  }

  @Override
  public BillInquiryResult inquireBill(String customerReference) {
    String path = "/api/v2/meters/" + encode(customerReference) + "/bill";
    try {
      SimpleHttpResponse response = sendSignedGet(path);
      JsonNode root = readJson(response.body());
      if (response.statusCode() == 200 && root != null && root.has("amountPiasters")) {
        BigDecimal piasters = root.get("amountPiasters").decimalValue();
        BigDecimal pounds = piasters.divide(PIASTERS_FACTOR, 2, RoundingMode.HALF_UP);
        String currency = root.path("currencyCode").asText("EGP");
        return BillInquiryResult.found(BILLER_CODE, customerReference, new Money(pounds, currency));
      }
      if (response.statusCode() == 404) {
        return BillInquiryResult.notFound(
            BILLER_CODE, customerReference, "METER_NOT_FOUND", "Meter not found");
      }
      return BillInquiryResult.notFound(
          BILLER_CODE, customerReference, "HTTP_" + response.statusCode(), "Inquiry failed");
    } catch (HttpTimeoutException ex) {
      return BillInquiryResult.notFound(
          BILLER_CODE, customerReference, "TIMEOUT", "ElectroCo v2 inquiry timed out");
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      return BillInquiryResult.notFound(
          BILLER_CODE, customerReference, "INTERRUPTED", "ElectroCo v2 inquiry interrupted");
    } catch (IOException ex) {
      return BillInquiryResult.notFound(
          BILLER_CODE, customerReference, "IO_ERROR", ex.getMessage());
    }
  }

  @Override
  public BillerPaymentResponse submitPayment(BillerPaymentRequest request) {
    Objects.requireNonNull(request, "request must not be null");
    String path = "/api/v2/payments";
    long amountPiasters = request.amount().getAmount()
        .multiply(PIASTERS_FACTOR)
        .setScale(0, RoundingMode.HALF_UP)
        .longValueExact();

    ObjectNode payload = objectMapper.createObjectNode();
    payload.put("externalRef", request.paymentReference());
    payload.put("meterId", request.customerReference());
    payload.put("amountPiasters", amountPiasters);

    try {
      String body = objectMapper.writeValueAsString(payload);
      SimpleHttpResponse response = sendSignedPost(path, body);
      JsonNode root = readJson(response.body());
      if (response.statusCode() == 200 && root != null) {
        String state = root.path("paymentState").asText("");
        if ("SETTLED".equalsIgnoreCase(state) || "PAID".equalsIgnoreCase(state)) {
          return BillerPaymentResponse.confirmed(root.path("providerTxnId").asText(null));
        }
        if ("DECLINED".equalsIgnoreCase(state) || "REJECTED".equalsIgnoreCase(state)) {
          return BillerPaymentResponse.rejected(
              root.path("reasonCode").asText("DECLINED"),
              root.path("reasonMessage").asText("Declined by ElectroCo v2"));
        }
        return BillerPaymentResponse.unknown("UNEXPECTED_STATE", response.body());
      }
      if (response.statusCode() == 422 || response.statusCode() == 400) {
        String code = root == null ? "DECLINED" : root.path("reasonCode").asText("DECLINED");
        String msg = root == null
            ? "Rejected by ElectroCo v2"
            : root.path("reasonMessage").asText("Rejected by ElectroCo v2");
        return BillerPaymentResponse.rejected(code, msg);
      }
      return BillerPaymentResponse.unknown(
          "HTTP_" + response.statusCode(), "Unconfirmed response from ElectroCo v2");
    } catch (HttpTimeoutException ex) {
      return BillerPaymentResponse.unknown("TIMEOUT", "ElectroCo v2 request timed out");
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      return BillerPaymentResponse.unknown("INTERRUPTED", "ElectroCo v2 request interrupted");
    } catch (IOException ex) {
      return BillerPaymentResponse.unknown("IO_ERROR", ex.getMessage());
    }
  }

  @Override
  public BillerQueryResult queryPaymentStatus(String paymentReference) {
    String path = "/api/v2/payments/" + encode(paymentReference) + "/status";
    try {
      SimpleHttpResponse response = sendSignedGet(path);
      if (response.statusCode() != 200) {
        return BillerQueryResult.UNKNOWN;
      }
      JsonNode root = readJson(response.body());
      if (root == null) {
        return BillerQueryResult.UNKNOWN;
      }
      return switch (root.path("paymentState").asText("").toUpperCase(Locale.ROOT)) {
        case "SETTLED", "PAID" -> BillerQueryResult.SUCCESS;
        case "DECLINED", "FAILED" -> BillerQueryResult.FAILED;
        default -> BillerQueryResult.UNKNOWN;
      };
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      return BillerQueryResult.UNKNOWN;
    } catch (IOException ex) {
      return BillerQueryResult.UNKNOWN;
    }
  }

  private SimpleHttpResponse sendSignedGet(String path) throws IOException, InterruptedException {
    String timestamp = String.valueOf(clock.instant().getEpochSecond());
    String signature = signer.sign(timestamp, "GET:" + path);
    HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
        .timeout(timeout)
        .header("X-Timestamp", timestamp)
        .header("X-Signature", signature)
        .GET()
        .build();
    HttpResponse<String> response =
        httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    return new SimpleHttpResponse(response.statusCode(), response.body());
  }

  private SimpleHttpResponse sendSignedPost(String path, String body)
      throws IOException, InterruptedException {
    String timestamp = String.valueOf(clock.instant().getEpochSecond());
    String signature = signer.sign(timestamp, body);
    HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
        .timeout(timeout)
        .header("Content-Type", "application/json")
        .header("X-Timestamp", timestamp)
        .header("X-Signature", signature)
        .POST(HttpRequest.BodyPublishers.ofString(body))
        .build();
    HttpResponse<String> response =
        httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    return new SimpleHttpResponse(response.statusCode(), response.body());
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