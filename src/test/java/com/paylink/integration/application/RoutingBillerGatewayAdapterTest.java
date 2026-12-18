package com.paylink.integration.application;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.paylink.integration.domain.BillInquiryResult;
import com.paylink.integration.domain.BillerPaymentRequest;
import com.paylink.integration.domain.BillerPaymentResponse;
import com.paylink.payment.application.payment.BillerQueryResult;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class RoutingBillerGatewayAdapterTest {

  @Test
  void routesDirectlyWhenPaymentBillerIsRegistered() {
    AtomicInteger aquaCalls = new AtomicInteger();
    BillerAdapter electro = stub("ELECTROCO", BillerQueryResult.SUCCESS, new AtomicInteger());
    BillerAdapter aqua = stub("AQUACO", BillerQueryResult.FAILED, aquaCalls);
    RoutingBillerGatewayAdapter gateway =
        new RoutingBillerGatewayAdapter(new BillerAdapterFactory(List.of(electro, aqua)));

    gateway.registerPaymentBiller("PAY-1", "ELECTROCO");

    assertEquals(BillerQueryResult.SUCCESS, gateway.queryPaymentStatus("PAY-1"));
    assertEquals(0, aquaCalls.get());
  }

  @Test
  void fallsBackAcrossAdaptersWhenReferenceIsNotRegistered() {
    BillerAdapter electro = stub("ELECTROCO", BillerQueryResult.UNKNOWN, new AtomicInteger());
    BillerAdapter topup = stub("TOPUPNET", BillerQueryResult.FAILED, new AtomicInteger());
    RoutingBillerGatewayAdapter gateway =
        new RoutingBillerGatewayAdapter(new BillerAdapterFactory(List.of(electro, topup)));

    assertEquals(BillerQueryResult.FAILED, gateway.queryPaymentStatus("PAY-99"));
  }

  @Test
  void returnsUnknownWhenNoAdapterKnowsPayment() {
    BillerAdapter electro = stub("ELECTROCO", BillerQueryResult.UNKNOWN, new AtomicInteger());
    RoutingBillerGatewayAdapter gateway =
        new RoutingBillerGatewayAdapter(new BillerAdapterFactory(List.of(electro)));

    assertEquals(BillerQueryResult.UNKNOWN, gateway.queryPaymentStatus("PAY-404"));
  }

  private static BillerAdapter stub(
      String code, BillerQueryResult result, AtomicInteger queryCounter) {
    return new BillerAdapter() {
      @Override
      public String billerCode() {
        return code;
      }

      @Override
      public BillInquiryResult inquireBill(String customerReference) {
        return BillInquiryResult.notFound(code, customerReference, "NA", "stub");
      }

      @Override
      public BillerPaymentResponse submitPayment(BillerPaymentRequest request) {
        return BillerPaymentResponse.unknown("NA", "stub");
      }

      @Override
      public BillerQueryResult queryPaymentStatus(String paymentReference) {
        queryCounter.incrementAndGet();
        return result;
      }
    };
  }
}