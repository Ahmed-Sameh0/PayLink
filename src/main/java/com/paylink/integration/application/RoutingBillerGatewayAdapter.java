package com.paylink.integration.application;

import com.paylink.payment.application.payment.BillerQueryResult;
import com.paylink.payment.application.payment.BillInquiry;
import com.paylink.payment.application.payment.BillerSubmissionResult;
import com.paylink.payment.application.ports.BillerGatewayPort;
import com.paylink.integration.domain.BillInquiryResult;
import com.paylink.integration.domain.BillerPaymentRequest;
import com.paylink.integration.domain.BillerPaymentResponse;
import com.paylink.shared.domain.Money;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/** Bridges {@link BillerGatewayPort} to multiple adapters without changing the payment module. */
public class RoutingBillerGatewayAdapter implements BillerGatewayPort {

  private final BillerAdapterFactory adapterFactory;
  private final Map<String, String> billerByReference = new ConcurrentHashMap<>();

  /** Creates a routing gateway backed by the given adapter factory. */
  public RoutingBillerGatewayAdapter(BillerAdapterFactory adapterFactory) {
    this.adapterFactory = Objects.requireNonNull(
        adapterFactory, "adapterFactory must not be null");
  }

  /** Records which biller owns a payment reference for direct status routing. */
  public void registerPaymentBiller(String paymentReference, String billerCode) {
    if (paymentReference == null || paymentReference.isBlank()) {
      throw new IllegalArgumentException("paymentReference must not be blank");
    }
    if (billerCode == null || billerCode.isBlank()) {
      throw new IllegalArgumentException("billerCode must not be blank");
    }
    billerByReference.put(paymentReference, billerCode);
  }

  @Override
  public BillInquiry inquireBill(String billerCode, String customerReference) {
    try {
      BillInquiryResult result =
          adapterFactory.getAdapter(billerCode).inquireBill(customerReference);
      if (!result.found()) {
        throw new BillerInquiryException(result.errorCode(), result.message());
      }
      return new BillInquiry(result.amountDue(), result.message());
    } catch (BillerInquiryException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new BillerInquiryException("BILLER_UNAVAILABLE", e.getMessage(), e);
    }
  }

  @Override
  public BillerSubmissionResult submitPayment(
      String billerCode, String paymentReference, String customerReference, Money amount) {
    registerPaymentBiller(paymentReference, billerCode);
    try {
      BillerPaymentResponse response = adapterFactory.getAdapter(billerCode).submitPayment(
          new BillerPaymentRequest(
              billerCode, paymentReference, customerReference, amount, null));
      return new BillerSubmissionResult(
          switch (response.outcome()) {
            case CONFIRMED -> BillerSubmissionResult.Outcome.CONFIRMED;
            case ACCEPTED -> BillerSubmissionResult.Outcome.ACCEPTED;
            case REJECTED -> BillerSubmissionResult.Outcome.REFUSED;
            case UNKNOWN -> BillerSubmissionResult.Outcome.UNKNOWN;
          },
          response.message());
    } catch (RuntimeException e) {
      return new BillerSubmissionResult(
          BillerSubmissionResult.Outcome.UNKNOWN, "Biller response unavailable");
    }
  }

  @Override
  public BillerQueryResult queryPaymentStatus(String paymentReference) {
    if (paymentReference == null || paymentReference.isBlank()) {
      throw new IllegalArgumentException("paymentReference must not be blank");
    }
    String billerCode = billerByReference.get(paymentReference);
    if (billerCode != null) {
      try {
        return adapterFactory.getAdapter(billerCode).queryPaymentStatus(paymentReference);
      } catch (RuntimeException e) {
        return BillerQueryResult.UNKNOWN;
      }
    }
    for (BillerAdapter adapter : adapterFactory.allAdapters()) {
      try {
        BillerQueryResult result = adapter.queryPaymentStatus(paymentReference);
        if (result != BillerQueryResult.UNKNOWN) {
          return result;
        }
      } catch (RuntimeException ignored) {
        // Continue probing the remaining adapters; no match is an unknown payment.
      }
    }
    return BillerQueryResult.UNKNOWN;
  }

  public static class BillerInquiryException extends RuntimeException {
    private final String code;

    public BillerInquiryException(String code, String message) {
      super(message);
      this.code = code;
    }

    public BillerInquiryException(String code, String message, Throwable cause) {
      super(message, cause);
      this.code = code;
    }

    public String getCode() {
      return code;
    }
  }
}