package com.paylink.integration.application;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.paylink.integration.domain.BillInquiryResult;
import com.paylink.integration.domain.BillerPaymentRequest;
import com.paylink.integration.domain.BillerPaymentResponse;
import com.paylink.payment.application.payment.BillInquiry;
import com.paylink.payment.application.payment.BillerSubmissionResult;
import com.paylink.payment.application.payment.BillerQueryResult;
import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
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

  @Test
  void inquiryReturnsTheBillerAmount() {
    BillerAdapter adapter = new BillerAdapter() {
      @Override
      public String billerCode() {
        return "ELECTROCO";
      }

      @Override
      public BillInquiryResult inquireBill(String customerReference) {
        return BillInquiryResult.found(
            "ELECTROCO", customerReference, new Money(new BigDecimal("350.00"), "EGP"));
      }

      @Override
      public BillerPaymentResponse submitPayment(BillerPaymentRequest request) {
        return BillerPaymentResponse.confirmed("TX-1");
      }

      @Override
      public BillerQueryResult queryPaymentStatus(String paymentReference) {
        return BillerQueryResult.UNKNOWN;
      }
    };
    RoutingBillerGatewayAdapter gateway =
        new RoutingBillerGatewayAdapter(new BillerAdapterFactory(List.of(adapter)));

    BillInquiry result = gateway.inquireBill("ELECTROCO", "12345678");

    assertEquals(new BigDecimal("350.00"), result.amountDue().getAmount());
  }

  @Test
  void submitMapsAsynchronousAcceptanceAndRegistersReferenceForRequery() {
    AtomicInteger queryCounter = new AtomicInteger();
    BillerAdapter adapter = new BillerAdapter() {
      @Override
      public String billerCode() {
        return "TOPUPNET";
      }

      @Override
      public BillInquiryResult inquireBill(String customerReference) {
        return BillInquiryResult.notFound("TOPUPNET", customerReference, "NA", "unsupported");
      }

      @Override
      public BillerPaymentResponse submitPayment(BillerPaymentRequest request) {
        return BillerPaymentResponse.accepted("waiting for callback");
      }

      @Override
      public BillerQueryResult queryPaymentStatus(String paymentReference) {
        queryCounter.incrementAndGet();
        return BillerQueryResult.SUCCESS;
      }
    };
    RoutingBillerGatewayAdapter gateway =
        new RoutingBillerGatewayAdapter(new BillerAdapterFactory(List.of(adapter)));

    BillerSubmissionResult result =
        gateway.submitPayment(
            "TOPUPNET", "PAY-ASYNC", "01012345678", new Money(new BigDecimal("50"), "EGP"));

    assertEquals(BillerSubmissionResult.Outcome.ACCEPTED, result.outcome());
    assertEquals(BillerQueryResult.SUCCESS, gateway.queryPaymentStatus("PAY-ASYNC"));
    assertEquals(1, queryCounter.get());
  }

  @Test
  void submitMapsAdapterErrorsToUnknown() {
    BillerAdapter adapter = new BillerAdapter() {
      @Override
      public String billerCode() {
        return "ELECTROCO";
      }

      @Override
      public BillInquiryResult inquireBill(String customerReference) {
        return BillInquiryResult.notFound("ELECTROCO", customerReference, "NA", "stub");
      }

      @Override
      public BillerPaymentResponse submitPayment(BillerPaymentRequest request) {
        throw new IllegalStateException("connection failed");
      }

      @Override
      public BillerQueryResult queryPaymentStatus(String paymentReference) {
        return BillerQueryResult.UNKNOWN;
      }
    };
    RoutingBillerGatewayAdapter gateway =
        new RoutingBillerGatewayAdapter(new BillerAdapterFactory(List.of(adapter)));

    BillerSubmissionResult result =
        gateway.submitPayment(
            "ELECTROCO", "PAY-ERROR", "12345678", new Money(new BigDecimal("100"), "EGP"));

    assertEquals(BillerSubmissionResult.Outcome.UNKNOWN, result.outcome());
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