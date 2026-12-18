package com.paylink.payment.application.payment;

import com.paylink.payment.application.event.PaymentLifecycleEvent;
import com.paylink.payment.application.event.PaymentLifecycleEvent.Type;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.RefundRequestRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.payment.domain.RefundRequest;
import com.paylink.payment.domain.RefundRequestStatus;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

public class ApproveRefund {

  private final PaymentRepository paymentRepository;
  private final RefundRequestRepository refundRequestRepository;
  private final WalletPort walletPort;
  private final Consumer<PaymentLifecycleEvent> eventPublisher;

  public ApproveRefund(
      PaymentRepository paymentRepository,
      RefundRequestRepository refundRequestRepository,
      WalletPort walletPort) {
    this(paymentRepository, refundRequestRepository, walletPort, event -> {});
  }

  public ApproveRefund(
      PaymentRepository paymentRepository,
      RefundRequestRepository refundRequestRepository,
      WalletPort walletPort,
      Consumer<PaymentLifecycleEvent> eventPublisher) {
    this.paymentRepository = Objects.requireNonNull(paymentRepository);
    this.refundRequestRepository = Objects.requireNonNull(refundRequestRepository);
    this.walletPort = Objects.requireNonNull(walletPort);
    this.eventPublisher = eventPublisher != null ? eventPublisher : event -> {};
  }

  public RefundRequest execute(UUID refundRequestId) {
    Optional<RefundRequest> existingRequest = refundRequestRepository.findById(refundRequestId);
    if (existingRequest.isEmpty()) {
      throw new IllegalArgumentException("Refund request not found");
    }

    RefundRequest refundRequest = existingRequest.get();
    if (refundRequest.getStatus() != RefundRequestStatus.UNDER_REVIEW) {
      throw new IllegalStateException("Only refund requests under review can be approved");
    }

    Optional<Payment> existingPayment =
        paymentRepository.findByReference(refundRequest.getPaymentReference());
    if (existingPayment.isEmpty()) {
      throw new IllegalArgumentException("Related payment not found");
    }

    Payment payment = existingPayment.get();
    if (payment.getStatus() != PaymentStatus.COMPLETED) {
      throw new IllegalStateException("Only completed payments can be refunded");
    }

    boolean refunded = walletPort.creditRefund(
        refundRequest.getId(),
        payment.getReference(),
        payment.getTotalAmount());
    if (!refunded) {
      throw new IllegalStateException("Wallet failed to process the refund");
    }

    refundRequest.approve();
    refundRequestRepository.save(refundRequest);
    eventPublisher.accept(PaymentLifecycleEvent.from(
        payment, Type.REFUNDED, "Completed payment refund approved", Instant.now()));
    return refundRequest;
  }
}
