package mock;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ElectroCo: electricity, REST + JSON, fast, amounts in pounds (API v1).
 *
 * <pre>
 * GET  /api/v1/bills/{meterNumber}   -> {"meterNumber","amountDue","currency"} | 404
 * POST /api/v1/payments              -> {"status":"PAID","billerTransactionId"} | 422 REJECTED
 * GET  /api/v1/payments/{reference}  -> {"status":"PAID"|"FAILED"|"NOT_FOUND"}
 * </pre>
 */
final class ElectroCoMock {

  static final String DEFAULT_AMOUNT_DUE = "350.00";

  private final Behavior behavior = new Behavior();
  /** paymentReference -> PAID or FAILED. A repeated reference returns the first result. */
  private final Map<String, String> payments = new ConcurrentHashMap<>();

  HttpServer start(int port) throws IOException {
    HttpServer server = Http.start(port);
    Http.adminEndpoints(server, behavior);

    server.createContext("/api/v1/bills/", ex -> {
      if (behavior.mode() == Behavior.Mode.ERROR) {
        Http.json(ex, 500, "{\"error\":\"INTERNAL_ERROR\"}");
        return;
      }
      String path = ex.getRequestURI().getPath();
      String meter = path.substring(path.lastIndexOf('/') + 1);
      if (!meter.matches("\\d{6,12}")) {
        Http.json(ex, 404, "{\"error\":\"METER_NOT_FOUND\"}");
        return;
      }
      Http.json(ex, 200, "{\"meterNumber\":\"" + meter + "\",\"amountDue\":"
          + DEFAULT_AMOUNT_DUE + ",\"currency\":\"EGP\"}");
    });

    server.createContext("/api/v1/payments", ex -> {
      String path = ex.getRequestURI().getPath();
      if ("GET".equals(ex.getRequestMethod())) {
        String ref = path.substring(path.lastIndexOf('/') + 1);
        String status = payments.getOrDefault(ref, "NOT_FOUND");
        Http.json(ex, 200, "{\"status\":\"" + status + "\"}");
        return;
      }
      if (behavior.mode() == Behavior.Mode.ERROR) {
        Http.json(ex, 500, "{\"error\":\"INTERNAL_ERROR\"}");
        return;
      }
      String body = Http.body(ex);
      String ref = Http.jsonField(body, "paymentReference");
      if (ref == null) {
        Http.json(ex, 400, "{\"error\":\"MISSING_REFERENCE\"}");
        return;
      }
      boolean refuse = behavior.mode() == Behavior.Mode.REFUSE;
      String result = payments.computeIfAbsent(ref, r -> refuse ? "FAILED" : "PAID");

      // The payment is recorded BEFORE the delay: a late answer still means "received".
      if (behavior.mode() == Behavior.Mode.SLOW) {
        Http.sleep(behavior.delayMs() >= 0 ? behavior.delayMs() : 12_000);
      }
      if ("PAID".equals(result)) {
        Http.json(ex, 200, "{\"status\":\"PAID\",\"billerTransactionId\":\"EC-" + ref + "\"}");
      } else {
        Http.json(ex, 422, "{\"status\":\"REJECTED\",\"errorCode\":\"ACCOUNT_SUSPENDED\","
            + "\"message\":\"Meter account is suspended\"}");
      }
    });
    return server;
  }
}
