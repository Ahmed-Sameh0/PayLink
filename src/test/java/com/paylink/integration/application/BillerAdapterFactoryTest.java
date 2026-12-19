package com.paylink.integration.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.integration.domain.BillInquiryResult;
import com.paylink.integration.domain.BillerPaymentRequest;
import com.paylink.integration.domain.BillerPaymentResponse;
import com.paylink.payment.application.payment.BillerQueryResult;
import java.util.List;
import org.junit.jupiter.api.Test;

class BillerAdapterFactoryTest {

  @Test
  void resolvesAdapterCaseInsensitively() {
    BillerAdapter electro = stubAdapter("ELECTROCO", BillerQueryResult.SUCCESS);
    BillerAdapterFactory factory = new BillerAdapterFactory(List.of(electro));

    assertSame(electro, factory.getAdapter("electroco"));
    assertEquals(1, factory.allAdapters().size());
  }

  @Test
  void rejectsUnsupportedBillerCode() {
    BillerAdapterFactory factory = new BillerAdapterFactory(List.of());
    assertThrows(BillerIntegrationException.class, () -> factory.getAdapter("UNKNOWN"));
  }

  @Test
  void rejectsDuplicateBillerCodeRegistration() {
    BillerAdapter first = stubAdapter("AQUACO", BillerQueryResult.SUCCESS);
    BillerAdapter second = stubAdapter("aquaco", BillerQueryResult.FAILED);
    assertThrows(
        IllegalArgumentException.class, () -> new BillerAdapterFactory(List.of(first, second)));
  }

  private static BillerAdapter stubAdapter(String code, BillerQueryResult queryResult) {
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
        return queryResult;
      }
    };
  }
}