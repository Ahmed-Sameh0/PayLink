package mock;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Tiny helpers so the mock servers need no library at all (JDK only). */
final class Http {

  private Http() {}

  static HttpServer start(int port) throws IOException {
    HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
    server.setExecutor(Executors.newCachedThreadPool());
    server.start();
    return server;
  }

  static String body(HttpExchange ex) throws IOException {
    try (InputStream in = ex.getRequestBody()) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  static void send(HttpExchange ex, int status, String contentType, String body)
      throws IOException {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    ex.getResponseHeaders().set("Content-Type", contentType + "; charset=utf-8");
    ex.sendResponseHeaders(status, bytes.length);
    ex.getResponseBody().write(bytes);
    ex.close();
  }

  static void json(HttpExchange ex, int status, String body) throws IOException {
    send(ex, status, "application/json", body);
  }

  static void xml(HttpExchange ex, int status, String body) throws IOException {
    send(ex, status, "application/xml", body);
  }

  /** Reads a simple JSON field ("name":"text" or "name":123.45) with a regex. */
  static String jsonField(String json, String name) {
    Matcher m = Pattern
        .compile("\"" + Pattern.quote(name) + "\"\\s*:\\s*(?:\"([^\"]*)\"|([-0-9.]+))")
        .matcher(json);
    if (!m.find()) {
      return null;
    }
    return m.group(1) != null ? m.group(1) : m.group(2);
  }

  /** Reads the text of an XML tag such as {@code <AccountNo>123</AccountNo>}. */
  static String xmlTag(String xml, String tag) {
    Matcher m = Pattern.compile("<" + tag + ">\\s*(.*?)\\s*</" + tag + ">", Pattern.DOTALL)
        .matcher(xml);
    return m.find() ? m.group(1) : null;
  }

  static Map<String, String> query(HttpExchange ex) {
    Map<String, String> result = new HashMap<>();
    String raw = ex.getRequestURI().getRawQuery();
    if (raw == null) {
      return result;
    }
    for (String pair : raw.split("&")) {
      String[] kv = pair.split("=", 2);
      result.put(kv[0], kv.length > 1 ? kv[1] : "");
    }
    return result;
  }

  /** Installs POST /admin/behavior and POST /admin/reset on a server. */
  static void adminEndpoints(HttpServer server, Behavior behavior) {
    server.createContext("/admin/behavior", ex -> {
      Map<String, String> q = query(ex);
      try {
        Behavior.Mode mode = Behavior.Mode.valueOf(q.getOrDefault("mode", "NORMAL"));
        long delay = Long.parseLong(q.getOrDefault("delayMs", "-1"));
        behavior.set(mode, delay);
        json(ex, 200, "{\"mode\":\"" + mode + "\",\"delayMs\":" + delay + "}");
      } catch (IllegalArgumentException e) {
        json(ex, 400, "{\"error\":\"unknown mode or delayMs\"}");
      }
    });
    server.createContext("/admin/reset", ex -> {
      behavior.reset();
      json(ex, 200, "{\"mode\":\"NORMAL\"}");
    });
  }

  static void sleep(long ms) {
    try {
      Thread.sleep(ms);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
