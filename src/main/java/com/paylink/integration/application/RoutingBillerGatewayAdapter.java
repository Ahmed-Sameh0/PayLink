package com.paylink.integration.application;

import com.paylink.payment.application.payment.BillerQueryResult;
import com.paylink.payment.application.ports.BillerGatewayPort;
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
  public BillerQueryResult queryPaymentStatus(String paymentReference) {
    if (paymentReference == null || paymentReference.isBlank()) {
      throw new IllegalArgumentException("paymentReference must not be blank");
    }
    String billerCode = billerByReference.get(paymentReference);
    if (billerCode != null) {
      return adapterFactory.getAdapter(billerCode).queryPaymentStatus(paymentReference);
    }
    for (BillerAdapter adapter : adapterFactory.allAdapters()) {
      BillerQueryResult result = adapter.queryPaymentStatus(paymentReference);
      if (result != BillerQueryResult.UNKNOWN) {
        return result;
      }
    }
    return BillerQueryResult.UNKNOWN;
  }
}