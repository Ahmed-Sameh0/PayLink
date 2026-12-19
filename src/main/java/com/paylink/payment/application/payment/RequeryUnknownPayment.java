package com.paylink.payment.application.payment;

import com.paylink.payment.application.event.PaymentLifecycleEvent;
import com.paylink.payment.application.event.PaymentLifecycleEvent.Type;
import com.paylink.payment.application.ports.BillerGatewayPort;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

public class RequeryUnknownPayment {

  private static final int MAX_REQUERY_ATTEMPTS = 3;

  private final PaymentRepository paymentRepository;
  private final BillerGatewayPort billerGatewayPort;
  private final WalletPort walletPort;
  private final RefundFailedPayment refundFailedPayment;
  private final Consumer<PaymentLifecycleEvent> eventPublisher;

  public RequeryUnknownPayment(
      PaymentRepository paymentRepository,
      BillerGatewayPort billerGatewayPort,
      WalletPort walletPort,
      RefundFailedPayment refundFailedPayment) {
    this(paymentRepository, billerGatewayPort, walletPort, refundFailedPayment, event -> {});
  }

  public RequeryUnknownPayment(
      PaymentRepository paymentRepository,
      BillerGatewayPort billerGatewayPort,
      WalletPort walletPort,
      RefundFailedPayment refundFailedPayment,
      Consumer<PaymentLifecycleEvent> eventPublisher) {
    this.paymentRepository = Objects.requireNonNull(paymentRepository);
    this.billerGatewayPort = Objects.requireNonNull(billerGatewayPort);
    this.walletPort = Objects.requireNonNull(walletPort);
    this.refundFailedPayment = Objects.requireNonNull(refundFailedPayment);
    this.eventPublisher = eventPublisher != null ? eventPublisher : event -> {};
  }

  public Payment execute(String reference) {
    Optional<Payment> existing = paymentRepository.findByReference(reference);
    if (existing.isEmpty()) {
      throw new IllegalArgumentException("Payment not found");
    }

    Payment payment = existing.get();
    if (payment.getStatus() != PaymentStatus.UNKNOWN) {
      throw new IllegalStateException("Only UNKNOWN payments can be requeried");
    }
    if (payment.getRequeryAttemptCount() >= MAX_REQUERY_ATTEMPTS) {
      throw new IllegalStateException("Maximum requery attempts reached");
    }

    BillerQueryResult result = billerGatewayPort.queryPaymentStatus(reference);
    payment.recordRequeryAttempt();

    switch (result) {
      case SUCCESS -> {
        boolean captured = walletPort.captureFunds(reference, payment.getTotalAmount());
        if (!captured) {
          throw new IllegalStateException("Failed to capture wallet funds");
        }
        payment.markAsCompleted("Biller confirmed payment success");
        paymentRepository.save(payment);
        eventPublisher.accept(PaymentLifecycleEvent.from(
            payment, Type.COMPLETED, null, Instant.now()));
      }
      case FAILED -> {
        payment.markAsFailed("Biller confirmed payment failure");
        paymentRepository.save(payment);
        eventPublisher.accept(PaymentLifecycleEvent.from(
            payment, Type.FAILED, "Biller confirmed payment failure", Instant.now()));
        return refundFailedPayment.execute(reference);
      }
      case UNKNOWN -> paymentRepository.save(payment);
    }

    return payment;
  }
}
