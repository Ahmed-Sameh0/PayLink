package com.paylink.integration.infrastructure.topupnet;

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
import java.io.IOException;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** TopUpNet mobile top-up adapter speaking asynchronous REST/JSON with callbacks. */
public class TopUpNetAdapter implements BillerAdapter {

  public static final String BILLER_CODE = "TOPUPNET";

  private final String baseUrl;
  private final String defaultCallbackUrl;
  private final BillerHttpClient httpClient;
  private final ObjectMapper objectMapper;

  /** Creates a TopUpNet adapter targeting the given base URL and default callback URL. */
  public TopUpNetAdapter(
      String baseUrl, String defaultCallbackUrl, BillerHttpClient httpClient) {
    if (baseUrl == null || baseUrl.isBlank()) {
      throw new IllegalArgumentException("baseUrl must not be blank");
    }
    this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    this.defaultCallbackUrl = defaultCallbackUrl;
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
    return BillInquiryResult.notFound(
        BILLER_CODE,
        customerReference,
        "NOT_SUPPORTED",
        "TopUpNet does not support bill inquiry");
  }

  @Override
  public BillerPaymentResponse submitPayment(BillerPaymentRequest request) {
    Objects.requireNonNull(request, "request must not be null");
    String url = baseUrl + "/api/topups";
    String callbackUrl = (request.callbackUrl() == null || request.callbackUrl().isBlank())
        ? defaultCallbackUrl
        : request.callbackUrl();

    ObjectNode payload = objectMapper.createObjectNode();
    payload.put("paymentReference", request.paymentReference());
    payload.put("phoneNumber", request.customerReference());
    payload.put("amount", request.amount().getAmount().setScale(2, RoundingMode.HALF_UP));
    if (callbackUrl != null && !callbackUrl.isBlank()) {
      payload.put("callbackUrl", callbackUrl);
    }

    try {
      SimpleHttpResponse response =
          httpClient.post(url, "application/json", objectMapper.writeValueAsString(payload));
      JsonNode root = readJson(response.body());
      if ((response.statusCode() == 202 || response.statusCode() == 200) && root != null) {
        if ("ACCEPTED".equalsIgnoreCase(root.path("status").asText(""))) {
          return BillerPaymentResponse.accepted("TopUpNet accepted request; awaiting callback");
        }
        return BillerPaymentResponse.unknown("UNEXPECTED_STATUS", response.body());
      }
      if (response.statusCode() == 400) {
        String code = root == null ? "BAD_REQUEST" : root.path("error").asText("BAD_REQUEST");
        return BillerPaymentResponse.rejected(code, "Invalid TopUpNet request");
      }
      return BillerPaymentResponse.unknown(
          "HTTP_" + response.statusCode(), "Unconfirmed response from TopUpNet");
    } catch (HttpTimeoutException ex) {
      return BillerPaymentResponse.unknown("TIMEOUT", "TopUpNet request timed out");
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      return BillerPaymentResponse.unknown("INTERRUPTED", "TopUpNet request interrupted");
    } catch (IOException ex) {
      return BillerPaymentResponse.unknown("IO_ERROR", ex.getMessage());
    }
  }

  @Override
  public BillerQueryResult queryPaymentStatus(String paymentReference) {
    String url = baseUrl + "/api/topups/" + encode(paymentReference);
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
        case "SUCCESS" -> BillerQueryResult.SUCCESS;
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