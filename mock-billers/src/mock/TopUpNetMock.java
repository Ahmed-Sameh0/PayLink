package mock;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * TopUpNet: mobile top-up, REST + JSON, asynchronous.
 *
 * <pre>
 * POST /api/topups           -> 202 {"status":"ACCEPTED"}   (final result comes by callback)
 * GET  /api/topups/{ref}     -> {"status":"PENDING"|"SUCCESS"|"FAILED"|"NOT_FOUND"}
 * callback: POST {callbackUrl} {"eventId","paymentReference","status":"SUCCESS"|"FAILED"}
 * </pre>
 *
 * <p>The real biller calls back "minutes later"; the mock uses callbackDelayMs
 * (default 3 s) so you can test without waiting.
 */
final class TopUpNetMock {

  private final Behavior behavior = new Behavior();
  private final long callbackDelayMs;
  private final String callbackSecret;
  private final HttpClient client = HttpClient.newHttpClient();
  private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
  private final Map<String, String> status = new ConcurrentHashMap<>();

  TopUpNetMock(long callbackDelayMs, String callbackSecret) {
    this.callbackDelayMs = callbackDelayMs;
    this.callbackSecret = callbackSecret;
  }

  HttpServer start(int port) throws IOException {
    HttpServer server = Http.start(port);
    Http.adminEndpoints(server, behavior);

    server.createContext("/api/topups", ex -> {
      String path = ex.getRequestURI().getPath();
      if ("GET".equals(ex.getRequestMethod())) {
        String ref = path.substring(path.lastIndexOf('/') + 1);
        Http.json(ex, 200, "{\"status\":\"" + status.getOrDefault(ref, "NOT_FOUND") + "\"}");
        return;
      }
      if (behavior.mode() == Behavior.Mode.ERROR) {
        Http.json(ex, 500, "{\"error\":\"INTERNAL_ERROR\"}");
        return;
      }
      String body = Http.body(ex);
      String ref = Http.jsonField(body, "paymentReference");
      String callbackUrl = Http.jsonField(body, "callbackUrl");
      if (ref == null) {
        Http.json(ex, 400, "{\"error\":\"MISSING_REFERENCE\"}");
        return;
      }
      if (behavior.mode() == Behavior.Mode.SLOW) {
        Http.sleep(behavior.delayMs() >= 0 ? behavior.delayMs() : 12_000);
      }
      // Only the first request for a reference starts a callback.
      if (status.putIfAbsent(ref, "PENDING") == null && callbackUrl != null
          && behavior.mode() != Behavior.Mode.NO_CALLBACK) {
        scheduleCallback(ref, callbackUrl);
      }
      Http.json(ex, 202, "{\"status\":\"ACCEPTED\"}");
    });
    return server;
  }

  private void scheduleCallback(String ref, String callbackUrl) {
    boolean failed = behavior.mode() == Behavior.Mode.CALLBACK_FAILED
        || behavior.mode() == Behavior.Mode.REFUSE;
    boolean duplicate = behavior.mode() == Behavior.Mode.DUPLICATE_CALLBACK;
    String finalStatus = failed ? "FAILED" : "SUCCESS";
    long delay = behavior.delayMs() >= 0 ? behavior.delayMs() : callbackDelayMs;

    scheduler.schedule(() -> {
      status.put(ref, finalStatus);
      String eventId = "evt-" + UUID.randomUUID();
      String json = "{\"eventId\":\"" + eventId + "\",\"paymentReference\":\"" + ref
          + "\",\"status\":\"" + finalStatus + "\"}";
      post(callbackUrl, json);
      if (duplicate) {
        post(callbackUrl, json); // same eventId on purpose
      }
    }, delay, TimeUnit.MILLISECONDS);
  }

  private void post(String url, String json) {
    try {
      HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
          .header("Content-Type", "application/json");
      if (callbackSecret != null && !callbackSecret.isBlank()) {
        request.header("X-TopUpNet-Callback-Secret", callbackSecret);
      }
      client.send(request.POST(HttpRequest.BodyPublishers.ofString(json)).build(),
          HttpResponse.BodyHandlers.discarding());
    } catch (IOException | InterruptedException | IllegalArgumentException e) {
      System.err.println("TopUpNet callback to " + url + " failed: " + e);
    }
  }
}
