package com.paylink.payment.config;

import com.paylink.catalog.application.ResolveBillerService;
import com.paylink.fees.application.CalculateFee;
import com.paylink.fraud.application.CheckFraud;
import com.paylink.fraud.application.ports.AccountVerificationPort;
import com.paylink.fraud.application.ports.PaymentActivityPort;
import com.paylink.payment.application.adapters.PaymentActivityAdapter;
import com.paylink.payment.application.adapters.PaymentLookupAdapter;
import com.paylink.payment.application.adapters.UnknownPaymentResolverAdapter;
import com.paylink.payment.application.payment.ApproveRefund;
import com.paylink.payment.application.payment.InitiatePayment;
import com.paylink.payment.application.payment.InquireBill;
import com.paylink.payment.application.payment.PayBill;
import com.paylink.payment.application.payment.ReceiveTopUpNetCallback;
import com.paylink.payment.application.payment.RefundFailedPayment;
import com.paylink.payment.application.payment.RequeryUnknownPayment;
import com.paylink.payment.application.ports.BillerGatewayPort;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.RefundRequestRepository;
import com.paylink.payment.application.ports.TopUpNetCallbackRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.reconciliation.application.ports.PaymentLookupPort;
import com.paylink.reconciliation.application.ports.UnknownPaymentResolverPort;
import java.time.Clock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentConfig {

  @Bean
  InquireBill inquireBill(BillerGatewayPort billerGatewayPort, CalculateFee calculateFee) {
    return new InquireBill(billerGatewayPort, calculateFee);
  }

  @Bean
  InitiatePayment initiatePayment(PaymentRepository paymentRepository) {
    return new InitiatePayment(paymentRepository);
  }

  @Bean
  RefundFailedPayment refundFailedPayment(
      PaymentRepository paymentRepository,
      WalletPort walletPort,
      ApplicationEventPublisher eventPublisher) {
    return new RefundFailedPayment(paymentRepository, walletPort, eventPublisher::publishEvent);
  }

  @Bean
  PayBill payBill(
      InitiatePayment initiatePayment,
      PaymentRepository paymentRepository,
      WalletPort walletPort,
      BillerGatewayPort billerGatewayPort,
      RefundFailedPayment refundFailedPayment,
      ResolveBillerService resolveBillerService,
      CalculateFee calculateFee,
      CheckFraud checkFraud,
      AccountVerificationPort accountVerification,
      Clock clock,
      ApplicationEventPublisher eventPublisher) {
    return new PayBill(
        initiatePayment,
        paymentRepository,
        walletPort,
        billerGatewayPort,
        refundFailedPayment,
        resolveBillerService,
        calculateFee,
        checkFraud,
        accountVerification,
        clock,
        eventPublisher::publishEvent);
  }

  @Bean
  RequeryUnknownPayment requeryUnknownPayment(
      PaymentRepository paymentRepository,
      BillerGatewayPort billerGatewayPort,
      WalletPort walletPort,
      RefundFailedPayment refundFailedPayment,
      ApplicationEventPublisher eventPublisher) {
    return new RequeryUnknownPayment(
        paymentRepository,
        billerGatewayPort,
        walletPort,
        refundFailedPayment,
        eventPublisher::publishEvent);
  }

  @Bean
  ApproveRefund approveRefund(
      PaymentRepository paymentRepository,
      RefundRequestRepository refundRequestRepository,
      WalletPort walletPort,
      ApplicationEventPublisher eventPublisher) {
    return new ApproveRefund(
        paymentRepository,
        refundRequestRepository,
        walletPort,
        eventPublisher::publishEvent);
  }

  @Bean
  ReceiveTopUpNetCallback receiveTopUpNetCallback(
      PaymentRepository paymentRepository,
      TopUpNetCallbackRepository callbackRepository,
      WalletPort walletPort,
      RefundFailedPayment refundFailedPayment,
      ApplicationEventPublisher eventPublisher) {
    return new ReceiveTopUpNetCallback(
        paymentRepository,
        callbackRepository,
        walletPort,
        refundFailedPayment,
        eventPublisher::publishEvent);
  }

  @Bean
  PaymentLookupPort paymentLookupPort(PaymentRepository paymentRepository) {
    return new PaymentLookupAdapter(paymentRepository);
  }

  @Bean
  UnknownPaymentResolverPort unknownPaymentResolverPort(
      PaymentRepository paymentRepository,
      WalletPort walletPort,
      RefundFailedPayment refundFailedPayment) {
    return new UnknownPaymentResolverAdapter(
        paymentRepository, walletPort, refundFailedPayment);
  }

  @Bean
  PaymentActivityPort paymentActivityPort(PaymentRepository paymentRepository) {
    return new PaymentActivityAdapter(paymentRepository);
  }
}
