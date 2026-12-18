package com.paylink.integration.infrastructure.aquaco;

import com.paylink.integration.application.BillerAdapter;
import com.paylink.integration.domain.BillInquiryResult;
import com.paylink.integration.domain.BillerPaymentRequest;
import com.paylink.integration.domain.BillerPaymentResponse;
import com.paylink.integration.infrastructure.http.BillerHttpClient;
import com.paylink.integration.infrastructure.http.BillerHttpClient.SimpleHttpResponse;
import com.paylink.payment.application.payment.BillerQueryResult;
import com.paylink.shared.domain.Money;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.http.HttpTimeoutException;
import java.util.Objects;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/** AquaCo water biller adapter speaking SOAP-style XML over HTTP. */
public class AquaCoAdapter implements BillerAdapter {

  public static final String BILLER_CODE = "AQUACO";

  private final String baseUrl;
  private final BillerHttpClient httpClient;

  /** Creates an AquaCo XML adapter targeting the given base URL. */
  public AquaCoAdapter(String baseUrl, BillerHttpClient httpClient) {
    if (baseUrl == null || baseUrl.isBlank()) {
      throw new IllegalArgumentException("baseUrl must not be blank");
    }
    this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    this.httpClient = Objects.requireNonNull(httpClient, "httpClient must not be null");
  }

  @Override
  public String billerCode() {
    return BILLER_CODE;
  }

  @Override
  public BillInquiryResult inquireBill(String customerReference) {
    String xml = "<InquiryRequest><AccountNo>"
        + escapeXml(customerReference)
        + "</AccountNo></InquiryRequest>";
    try {
      SimpleHttpResponse response =
          httpClient.post(baseUrl + "/aquaco/inquiry", "application/xml", xml);
      if (response.statusCode() != 200) {
        return BillInquiryResult.notFound(
            BILLER_CODE, customerReference, "HTTP_" + response.statusCode(), "Inquiry failed");
      }
      Document doc = parseXml(response.body());
      String code = tagValue(doc, "ResultCode");
      String message = tagValue(doc, "ResultMessage");
      String billAmount = tagValue(doc, "BillAmount");
      if ("0".equals(code) && billAmount != null) {
        Money amount = new Money(new BigDecimal(billAmount.trim()), "EGP");
        return BillInquiryResult.found(BILLER_CODE, customerReference, amount);
      }
      return BillInquiryResult.notFound(
          BILLER_CODE, customerReference, code == null ? "INVALID_XML" : code, message);
    } catch (HttpTimeoutException ex) {
      return BillInquiryResult.notFound(
          BILLER_CODE, customerReference, "TIMEOUT", "AquaCo inquiry timed out");
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      return BillInquiryResult.notFound(
          BILLER_CODE, customerReference, "INTERRUPTED", "AquaCo inquiry interrupted");
    } catch (IOException | IllegalArgumentException ex) {
      return BillInquiryResult.notFound(
          BILLER_CODE, customerReference, "PARSE_OR_IO_ERROR", ex.getMessage());
    }
  }

  @Override
  public BillerPaymentResponse submitPayment(BillerPaymentRequest request) {
    Objects.requireNonNull(request, "request must not be null");
    String amount = request.amount().getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString();
    String xml = "<PaymentRequest><TxnRef>"
        + escapeXml(request.paymentReference())
        + "</TxnRef><AccountNo>"
        + escapeXml(request.customerReference())
        + "</AccountNo><Amount>"
        + amount
        + "</Amount></PaymentRequest>";

    try {
      SimpleHttpResponse response =
          httpClient.post(baseUrl + "/aquaco/payment", "application/xml", xml);
      if (response.statusCode() != 200) {
        return BillerPaymentResponse.unknown(
            "HTTP_" + response.statusCode(), "Unconfirmed response from AquaCo");
      }
      Document doc = parseXml(response.body());
      String code = tagValue(doc, "ResultCode");
      String message = tagValue(doc, "ResultMessage");
      if (code == null || "999".equals(code)) {
        return BillerPaymentResponse.unknown(
            code == null ? "INVALID_XML" : code,
            message == null ? "AquaCo system error" : message);
      }
      if ("0".equals(code)) {
        return BillerPaymentResponse.confirmed(request.paymentReference());
      }
      return BillerPaymentResponse.rejected(
          code, message == null ? "Payment rejected by AquaCo" : message);
    } catch (HttpTimeoutException ex) {
      return BillerPaymentResponse.unknown("TIMEOUT", "AquaCo payment timed out");
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      return BillerPaymentResponse.unknown("INTERRUPTED", "AquaCo payment interrupted");
    } catch (IOException ex) {
      return BillerPaymentResponse.unknown("IO_ERROR", ex.getMessage());
    }
  }

  @Override
  public BillerQueryResult queryPaymentStatus(String paymentReference) {
    String xml = "<StatusRequest><TxnRef>"
        + escapeXml(paymentReference)
        + "</TxnRef></StatusRequest>";
    try {
      SimpleHttpResponse response =
          httpClient.post(baseUrl + "/aquaco/status", "application/xml", xml);
      if (response.statusCode() != 200) {
        return BillerQueryResult.UNKNOWN;
      }
      Document doc = parseXml(response.body());
      String code = tagValue(doc, "ResultCode");
      if ("0".equals(code)) {
        return BillerQueryResult.SUCCESS;
      }
      if ("101".equals(code) || "102".equals(code) || "105".equals(code)) {
        return BillerQueryResult.FAILED;
      }
      return BillerQueryResult.UNKNOWN;
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      return BillerQueryResult.UNKNOWN;
    } catch (IOException ex) {
      return BillerQueryResult.UNKNOWN;
    }
  }

  private static Document parseXml(String xml) throws IOException {
    if (xml == null || xml.isBlank()) {
      throw new IOException("Empty XML response from AquaCo");
    }
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
      factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
      factory.setExpandEntityReferences(false);
      DocumentBuilder builder = factory.newDocumentBuilder();
      return builder.parse(new InputSource(new StringReader(xml)));
    } catch (ParserConfigurationException | SAXException ex) {
      throw new IOException("Failed to parse AquaCo XML response", ex);
    }
  }

  private static String tagValue(Document doc, String tagName) {
    NodeList nodes = doc.getElementsByTagName(tagName);
    if (nodes.getLength() == 0) {
      return null;
    }
    String text = nodes.item(0).getTextContent();
    return text == null ? null : text.trim();
  }

  private static String escapeXml(String value) {
    return value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;");
  }
}