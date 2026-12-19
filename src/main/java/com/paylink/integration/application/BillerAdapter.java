package com.paylink.integration.application;

import com.paylink.integration.domain.BillInquiryResult;
import com.paylink.integration.domain.BillerPaymentRequest;
import com.paylink.integration.domain.BillerPaymentResponse;
import com.paylink.payment.application.payment.BillerQueryResult;

/** Unified port hiding each external biller protocol behind one contract (Adapter pattern). */
public interface BillerAdapter {

  /** Returns the unique uppercase biller code handled by this adapter. */
  String billerCode();

  /** Queries the current amount due for a customer account, meter, or phone number. */
  BillInquiryResult inquireBill(String customerReference);

  /** Submits a payment request to the external biller. */
  BillerPaymentResponse submitPayment(BillerPaymentRequest request);

  /** Queries the final status of a previously submitted payment reference. */
  BillerQueryResult queryPaymentStatus(String paymentReference);
}