package com.paylink.payment.application.payment;

import com.paylink.payment.application.event.PaymentLifecycleEvent;
import com.paylink.payment.application.event.PaymentLifecycleEvent.Type;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.TopUpNetCallbackRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.payment.domain.Payment;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

public class ReceiveTopUpNetCallback {

  private final PaymentRepository paymentRepository;
  private final TopUpNetCallbackRepository callbackRepository;
  private final WalletPort walletPort;
  private final RefundFailedPayment refundFailedPayment;
  private final Consumer<PaymentLifecycleEvent> eventPublisher;

  public ReceiveTopUpNetCallback(
      PaymentRepository paymentRepository,
      TopUpNetCallbackRepository callbackRepository,
      WalletPort walletPort,
      RefundFailedPayment refundFailedPayment) {
    this(paymentRepository, callbackRepository, walletPort, refundFailedPayment, event -> {});
  }

  public ReceiveTopUpNetCallback(
      PaymentRepository paymentRepository,
      TopUpNetCallbackRepository callbackRepository,
      WalletPort walletPort,
      RefundFailedPayment refundFailedPayment,
      Consumer<PaymentLifecycleEvent> eventPublisher) {
    this.paymentRepository = Objects.requireNonNull(paymentRepository);
    this.callbackRepository = Objects.requireNonNull(callbackRepository);
    this.walletPort = Objects.requireNonNull(walletPort);
    this.refundFailedPayment = Objects.requireNonNull(refundFailedPayment);
    this.eventPublisher = eventPublisher != null ? eventPublisher : event -> {};
  }

  public void execute(
      String eventId,
      String paymentReference,
      TopUpNetCallbackResult result) {

    if (eventId == null || eventId.isBlank()) {
      throw new IllegalArgumentException("Event ID cannot be empty");
    }
    if (paymentReference == null || paymentReference.isBlank()) {
      throw new IllegalArgumentException("Payment reference cannot be empty");
    }
    Objects.requireNonNull(result, "Callback result cannot be null");

    if (callbackRepository.existsByEventId(eventId)) {
      return;
    }

    Optional<Payment> existing = paymentRepository.findByReference(paymentReference);
    if (existing.isEmpty()) {
      throw new IllegalArgumentException("Payment not found");
    }
    Payment payment = existing.get();

    switch (payment.getStatus()) {
      case SENT_TO_BILLER:
      case UNKNOWN:
        if (result == TopUpNetCallbackResult.SUCCESS) {
          boolean captured = walletPort.captureFunds(paymentReference, payment.getTotalAmount());
          if (!captured) {
            throw new IllegalStateException("Failed to capture wallet funds");
          }
          payment.markAsCompleted("TopUpNet confirmed payment success");
          paymentRepository.save(payment);
          eventPublisher.accept(PaymentLifecycleEvent.from(
              payment, Type.COMPLETED, null, Instant.now()));
        } else {
          payment.markAsFailed("TopUpNet confirmed payment failure");
          paymentRepository.save(payment);
          eventPublisher.accept(PaymentLifecycleEvent.from(
              payment, Type.FAILED, "TopUpNet confirmed payment failure", Instant.now()));
          refundFailedPayment.execute(paymentReference);
        }
        break;

      case FAILED:
        if (result == TopUpNetCallbackResult.FAILED) {
          refundFailedPayment.execute(paymentReference);
        } else {
          throw new IllegalStateException("Conflicting callback result for failed payment");
        }
        break;

      case COMPLETED:
        if (result != TopUpNetCallbackResult.SUCCESS) {
          throw new IllegalStateException("Conflicting callback result for completed payment");
        }
        break;

      case REFUNDED:
        if (result != TopUpNetCallbackResult.FAILED) {
          throw new IllegalStateException("Conflicting callback result for refunded payment");
        }
        break;

      case INITIATED:
      case FUNDS_HELD:
      case REJECTED:
        throw new IllegalStateException("Payment is not in a valid state for TopUpNet callback");

      default:
        throw new IllegalStateException("Unsupported payment state");
    }

    callbackRepository.markAsProcessed(eventId);
  }
}
