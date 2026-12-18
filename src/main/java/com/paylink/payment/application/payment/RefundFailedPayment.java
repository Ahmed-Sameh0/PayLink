package com.paylink.payment.application.payment;

import com.paylink.payment.application.event.PaymentLifecycleEvent;
import com.paylink.payment.application.event.PaymentLifecycleEvent.Type;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

public class RefundFailedPayment {

  private final PaymentRepository paymentRepository;
  private final WalletPort walletPort;
  private final Consumer<PaymentLifecycleEvent> eventPublisher;

  public RefundFailedPayment(
      PaymentRepository paymentRepository,
      WalletPort walletPort) {
    this(paymentRepository, walletPort, event -> {});
  }

  public RefundFailedPayment(
      PaymentRepository paymentRepository,
      WalletPort walletPort,
      Consumer<PaymentLifecycleEvent> eventPublisher) {
    this.paymentRepository = Objects.requireNonNull(paymentRepository);
    this.walletPort = Objects.requireNonNull(walletPort);
    this.eventPublisher = eventPublisher != null ? eventPublisher : event -> {};
  }

  public Payment execute(String reference) {
    Optional<Payment> existing = paymentRepository.findByReference(reference);
    if (existing.isEmpty()) {
      throw new IllegalArgumentException("Payment not found");
    }

    Payment payment = existing.get();
    if (payment.getStatus() != PaymentStatus.FAILED) {
      throw new IllegalStateException("Only failed payments can be refunded");
    }

    boolean released = walletPort.releaseFunds(reference, payment.getTotalAmount());
    if (!released) {
      throw new IllegalStateException("Failed to release wallet funds");
    }

    payment.markAsRefunded("Wallet funds successfully released");
    paymentRepository.save(payment);
    eventPublisher.accept(PaymentLifecycleEvent.from(
        payment, Type.REFUNDED, "Wallet funds successfully released", Instant.now()));
    return payment;
  }
}
