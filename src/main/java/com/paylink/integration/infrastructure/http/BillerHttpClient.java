package com.paylink.integration.infrastructure.http;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;

/** Thin HTTP client wrapper enforcing per-request timeouts for external billers. */
public class BillerHttpClient {

  private final HttpClient httpClient;
  private final Duration timeout;

  /** Creates an HTTP client using the given connect and request timeout. */
  public BillerHttpClient(Duration timeout) {
    this.timeout = Objects.requireNonNull(timeout, "timeout must not be null");
    if (timeout.isZero() || timeout.isNegative()) {
      throw new IllegalArgumentException("timeout must be positive");
    }
    this.httpClient = HttpClient.newBuilder()
        .connectTimeout(timeout)
        .build();
  }

  /** Sends a GET request and returns status code and body. */
  public SimpleHttpResponse get(String url) throws IOException, InterruptedException {
    HttpRequest request = HttpRequest.newBuilder(URI.create(url))
        .timeout(timeout)
        .GET()
        .build();
    return execute(request);
  }

  /** Sends a POST request with the given content type and body. */
  public SimpleHttpResponse post(String url, String contentType, String body)
      throws IOException, InterruptedException {
    HttpRequest request = HttpRequest.newBuilder(URI.create(url))
        .timeout(timeout)
        .header("Content-Type", contentType)
        .POST(HttpRequest.BodyPublishers.ofString(body))
        .build();
    return execute(request);
  }

  private SimpleHttpResponse execute(HttpRequest request)
      throws IOException, InterruptedException {
    HttpResponse<String> response =
        httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    return new SimpleHttpResponse(response.statusCode(), response.body());
  }

  /** Immutable HTTP response snapshot containing status code and raw text body. */
  public record SimpleHttpResponse(int statusCode, String body) {}
}