package mock;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * AquaCo: water bills, SOAP-style XML over HTTP, slow (2-4 s), its own error codes.
 *
 * <pre>
 * POST /aquaco/inquiry  &lt;InquiryRequest&gt;&lt;AccountNo/&gt;           -> &lt;InquiryResponse&gt;
 * POST /aquaco/payment  &lt;PaymentRequest&gt;&lt;TxnRef/&gt;&lt;AccountNo/&gt;&lt;Amount/&gt; -> &lt;PaymentResponse&gt;
 * POST /aquaco/status   &lt;StatusRequest&gt;&lt;TxnRef/&gt;                -> &lt;StatusResponse&gt;
 * ResultCode: 0 ok | 101 account not found | 102 amount above bill
 *             | 105 account suspended | 404 unknown transaction | 999 system error
 * </pre>
 */
final class AquaCoMock {

  static final BigDecimal BILL_AMOUNT = new BigDecimal("200.00");

  private final Behavior behavior = new Behavior();
  private final long minDelayMs;
  private final long maxDelayMs;
  /** TxnRef -> ResultCode of the first attempt. */
  private final Map<String, String> payments = new ConcurrentHashMap<>();

  AquaCoMock(long minDelayMs, long maxDelayMs) {
    this.minDelayMs = minDelayMs;
    this.maxDelayMs = maxDelayMs;
  }

  private void delay() {
    long ms = behavior.mode() == Behavior.Mode.SLOW && behavior.delayMs() >= 0
        ? behavior.delayMs()
        : minDelayMs + (maxDelayMs > minDelayMs
            ? ThreadLocalRandom.current().nextLong(maxDelayMs - minDelayMs) : 0);
    Http.sleep(ms);
  }

  private static String response(String root, String code, String message, String extra) {
    return "<" + root + "><ResultCode>" + code + "</ResultCode><ResultMessage>"
        + message + "</ResultMessage>" + extra + "</" + root + ">";
  }

  HttpServer start(int port) throws IOException {
    HttpServer server = Http.start(port);
    Http.adminEndpoints(server, behavior);

    server.createContext("/aquaco/inquiry", ex -> {
      String account = Http.xmlTag(Http.body(ex), "AccountNo");
      delay();
      if (behavior.mode() == Behavior.Mode.ERROR) {
        Http.xml(ex, 200, response("InquiryResponse", "999", "SYSTEM_ERROR", ""));
      } else if (account == null || !account.matches("\\d{6,12}")) {
        Http.xml(ex, 200, response("InquiryResponse", "101", "ACCOUNT_NOT_FOUND", ""));
      } else {
        Http.xml(ex, 200, response("InquiryResponse", "0", "OK",
            "<AccountNo>" + account + "</AccountNo><BillAmount>" + BILL_AMOUNT
                + "</BillAmount>"));
      }
    });

    server.createContext("/aquaco/payment", ex -> {
      String body = Http.body(ex);
      String txn = Http.xmlTag(body, "TxnRef");
      String account = Http.xmlTag(body, "AccountNo");
      String amountText = Http.xmlTag(body, "Amount");
      delay();
      if (behavior.mode() == Behavior.Mode.ERROR) {
        Http.xml(ex, 200, response("PaymentResponse", "999", "SYSTEM_ERROR", ""));
        return;
      }
      String code;
      if (txn == null || account == null || amountText == null) {
        code = "999";
      } else if (!account.matches("\\d{6,12}")) {
        code = "101";
      } else if (behavior.mode() == Behavior.Mode.REFUSE) {
        code = "105";
      } else if (new BigDecimal(amountText).compareTo(BILL_AMOUNT) > 0) {
        code = "102";
      } else {
        code = "0";
      }
      if (txn != null) {
        // A repeated TxnRef returns the first result (the biller de-duplicates).
        final String firstAttempt = code;
        code = payments.computeIfAbsent(txn, t -> firstAttempt);
      }
      Http.xml(ex, 200, response("PaymentResponse", code, messageFor(code), ""));
    });

    server.createContext("/aquaco/status", ex -> {
      String txn = Http.xmlTag(Http.body(ex), "TxnRef");
      String code = txn == null ? null : payments.get(txn);
      if (code == null) {
        Http.xml(ex, 200, response("StatusResponse", "404", "TRANSACTION_NOT_FOUND", ""));
      } else {
        Http.xml(ex, 200, response("StatusResponse", code, messageFor(code), ""));
      }
    });
    return server;
  }

  static String messageFor(String code) {
    return switch (code) {
      case "0" -> "OK";
      case "101" -> "ACCOUNT_NOT_FOUND";
      case "102" -> "AMOUNT_EXCEEDS_BILL";
      case "105" -> "ACCOUNT_SUSPENDED";
      default -> "SYSTEM_ERROR";
    };
  }
}
