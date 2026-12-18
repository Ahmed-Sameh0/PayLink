package com.paylink.payment.application.payment;

import com.paylink.catalog.application.ResolveBillerService;
import com.paylink.fees.application.CalculateFee;
import com.paylink.fraud.application.CheckFraud;
import com.paylink.fraud.application.ports.AccountVerificationPort;
import com.paylink.fraud.domain.FraudCheckRequest;
import com.paylink.payment.application.event.PaymentLifecycleEvent;
import com.paylink.payment.application.event.PaymentLifecycleEvent.Type;
import com.paylink.payment.application.ports.BillerGatewayPort;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.shared.domain.Money;
import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

public class PayBill {

  private final InitiatePayment initiatePayment;
  private final PaymentRepository paymentRepository;
  private final WalletPort walletPort;
  private final BillerGatewayPort billerGatewayPort;
  private final RefundFailedPayment refundFailedPayment;
  private final ResolveBillerService resolveBillerService;
  private final CalculateFee calculateFee;
  private final CheckFraud checkFraud;
  private final AccountVerificationPort accountVerification;
  private final Clock clock;
  private final Consumer<PaymentLifecycleEvent> eventPublisher;

  public PayBill(
      InitiatePayment initiatePayment,
      PaymentRepository paymentRepository,
      WalletPort walletPort,
      BillerGatewayPort billerGatewayPort,
      RefundFailedPayment refundFailedPayment,
      ResolveBillerService resolveBillerService,
      CalculateFee calculateFee,
      CheckFraud checkFraud,
      AccountVerificationPort accountVerification,
      Clock clock) {
    this(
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
        event -> {});
  }

  public PayBill(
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
      Consumer<PaymentLifecycleEvent> eventPublisher) {

    this.initiatePayment = Objects.requireNonNull(initiatePayment);
    this.paymentRepository = Objects.requireNonNull(paymentRepository);
    this.walletPort = Objects.requireNonNull(walletPort);
    this.billerGatewayPort = Objects.requireNonNull(billerGatewayPort);
    this.refundFailedPayment = Objects.requireNonNull(refundFailedPayment);
    this.resolveBillerService = Objects.requireNonNull(resolveBillerService);
    this.calculateFee = Objects.requireNonNull(calculateFee);
    this.checkFraud = Objects.requireNonNull(checkFraud);
    this.accountVerification = Objects.requireNonNull(accountVerification);
    this.clock = Objects.requireNonNull(clock);
    this.eventPublisher = eventPublisher != null ? eventPublisher : event -> {};
  }

  public Payment execute(
      String reference,
      String idempotencyKey,
      String customerId,
      String billerCode,
      String serviceType,
      String customerReference,
      Money billAmount,
      Map<String, String> inputs) {

    resolveBillerService.execute(billerCode, serviceType, inputs, billAmount);
    Money feeAmount = calculateFee.execute(billerCode, billAmount);
    Money totalAmount = billAmount.add(feeAmount);

    Payment payment = initiatePayment.execute(
        reference,
        idempotencyKey,
        customerId,
        billerCode,
        billAmount,
        feeAmount,
        totalAmount);

    if (payment.getStatus() != PaymentStatus.INITIATED) {
      return payment;
    }

    var fraudDecision = checkFraud.execute(new FraudCheckRequest(
        customerId,
        accountVerification.verificationLevel(customerId),
        totalAmount,
        clock.instant()));
    if (!fraudDecision.approved()) {
      payment.markAsRejected(fraudDecision.message());
      paymentRepository.save(payment);
      publish(payment, Type.FAILED, fraudDecision.message());
      return payment;
    }

    boolean held = walletPort.holdFunds(
        UUID.fromString(customerId),
        reference,
        totalAmount);

    if (!held) {
      payment.markAsRejected("Insufficient wallet funds");
      paymentRepository.save(payment);
      publish(payment, Type.FAILED, "Insufficient wallet funds");
      return payment;
    }

    payment.markAsFundsHeld("Wallet funds reserved");
    paymentRepository.save(payment);

    payment.markAsSentToBiller("Submitting payment to biller");
    paymentRepository.save(payment);

    BillerSubmissionResult result = billerGatewayPort.submitPayment(
        billerCode,
        reference,
        customerReference,
        billAmount);

    switch (result.outcome()) {
      case CONFIRMED -> {
        boolean captured = walletPort.captureFunds(reference, totalAmount);
        if (!captured) {
          throw new IllegalStateException("Failed to capture wallet funds");
        }
        payment.markAsCompleted("Biller confirmed payment success");
        paymentRepository.save(payment);
        publish(payment, Type.COMPLETED, null);
      }
      case REFUSED -> {
        String reason = result.reason() == null ? "Biller refused payment" : result.reason();
        payment.markAsFailed(reason);
        paymentRepository.save(payment);
        publish(payment, Type.FAILED, reason);
        return refundFailedPayment.execute(reference);
      }
      case UNKNOWN -> {
        String reason = result.reason() == null ? "Biller payment status unknown" : result.reason();
        payment.markAsUnknown(reason);
        paymentRepository.save(payment);
        publish(payment, Type.PROCESSING, reason);
      }
      case ACCEPTED -> publish(
          payment, Type.PROCESSING, "Payment accepted by biller and awaiting confirmation");
    }

    return payment;
  }

  private void publish(Payment payment, Type type, String reason) {
    eventPublisher.accept(PaymentLifecycleEvent.from(payment, type, reason, clock.instant()));
  }
}
