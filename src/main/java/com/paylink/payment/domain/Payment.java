package com.paylink.payment.domain;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.paylink.shared.domain.Money;

public class Payment {
    private final List<PaymentHistory> histories =new ArrayList<>();
   private final String reference;
    private final  String idempotencyKey;
    private final Money billAmount;
    private final Money feeAmount;

    private  final Money totalAmount;
    private PaymentStatus status;
    private int requeryAttemptCount;
    private final Instant createdAt;
 private final String customerId;
        private final String billerCode;
   public Payment(
        String reference,
        String idempotencyKey,
        String customerId,
        String billerCode,
        Money billAmount,
        Money feeAmount,
        Money totalAmount) {

    Objects.requireNonNull(reference, "reference cannot be null");
    Objects.requireNonNull(idempotencyKey, "idempotencyKey cannot be null");
    Objects.requireNonNull(customerId, "customerId cannot be null");
    Objects.requireNonNull(billerCode, "billerCode cannot be null");
    Objects.requireNonNull(billAmount, "billAmount cannot be null");
    Objects.requireNonNull(feeAmount, "feeAmount cannot be null");
    Objects.requireNonNull(totalAmount, "totalAmount cannot be null");

    if (reference.isBlank()) {
        throw new IllegalArgumentException("reference cannot be blank");
    }
    if (idempotencyKey.isBlank()) {
        throw new IllegalArgumentException("idempotencyKey cannot be blank");
    }
    if (customerId.isBlank()) {
        throw new IllegalArgumentException("customerId cannot be blank");
    }
    if (billerCode.isBlank()) {
        throw new IllegalArgumentException("billerCode cannot be blank");
    }
    if (!billAmount.getCurrency().equals(feeAmount.getCurrency())
            || !billAmount.getCurrency().equals(totalAmount.getCurrency())) {
        throw new IllegalArgumentException("All money amounts must share the same currency");
    }
    if (billAmount.getAmount().add(feeAmount.getAmount()).compareTo(totalAmount.getAmount()) != 0) {
        throw new IllegalArgumentException("totalAmount must equal billAmount + feeAmount");
    }

    this.reference = reference;
    this.idempotencyKey = idempotencyKey;
    this.customerId = customerId;
    this.billerCode = billerCode;
    this.billAmount = billAmount;
    this.feeAmount = feeAmount;
    this.totalAmount = totalAmount;
    this.status = PaymentStatus.INITIATED;
    this.requeryAttemptCount = 0;
    this.createdAt = Instant.now();
}

private void transitionTo(PaymentStatus to, String reason) {
    Objects.requireNonNull(reason, "reason can not be null");
    PaymentStatus from = this.status;

    PaymentHistory history = new PaymentHistory(from, to, reason);
    histories.add(history);

    this.status = to;
}
    public void markAsFundsHeld(String reason)
    {

        if(status!=PaymentStatus.INITIATED)
        {
        throw new IllegalStateException("Cannot mark payment as FUNDS_HELD when status is " + this.status);
        }
        transitionTo(PaymentStatus.FUNDS_HELD,reason);
    }public void markAsSentToBiller(String reason) {
        if (this.status != PaymentStatus.FUNDS_HELD) {
            throw new IllegalStateException("Cannot mark payment as SENT_TO_BILLER when status is " + this.status);
        }
        transitionTo(PaymentStatus.SENT_TO_BILLER, reason);
    }

    public void markAsCompleted(String reason) {
        if (this.status != PaymentStatus.SENT_TO_BILLER && this.status != PaymentStatus.UNKNOWN) {
            throw new IllegalStateException("Cannot mark payment as COMPLETED when status is " + this.status);
        }
        transitionTo(PaymentStatus.COMPLETED, reason);
    }

    public void markAsFailed(String reason) {
        if (this.status != PaymentStatus.SENT_TO_BILLER&& this.status != PaymentStatus.UNKNOWN) {
            throw new IllegalStateException("Cannot mark payment as FAILED when status is " + this.status);
        }
        transitionTo(PaymentStatus.FAILED, reason);
    }

    public void markAsUnknown(String reason) {
        if (this.status != PaymentStatus.SENT_TO_BILLER) {
            throw new IllegalStateException("Cannot mark payment as UNKNOWN when status is " + this.status);
        }
        transitionTo(PaymentStatus.UNKNOWN, reason);
    }

    public void markAsRefunded(String reason) {
        if (this.status != PaymentStatus.FAILED) {
            throw new IllegalStateException("Cannot mark payment as REFUNDED when status is " + this.status);
        }
        transitionTo(PaymentStatus.REFUNDED, reason);
    }

    public void markAsRejected(String reason) {
        if (this.status != PaymentStatus.INITIATED) {
            throw new IllegalStateException("Cannot mark payment as REJECTED when status is " + this.status);
        }
        transitionTo(PaymentStatus.REJECTED, reason);
    }


    public void recordRequeryAttempt()
    {
        requeryAttemptCount++;
    }

   private Payment(
        String reference,
        String idempotencyKey,
        String customerId,
        String billerCode,
        Money billAmount,
        Money feeAmount,
        Money totalAmount,
        PaymentStatus status,
        int requeryAttemptCount,
        Instant createdAt,
        List<PaymentHistory> histories) {

    this.reference = Objects.requireNonNull(reference);
    this.idempotencyKey = Objects.requireNonNull(idempotencyKey);
    this.customerId = Objects.requireNonNull(customerId);
    this.billerCode = Objects.requireNonNull(billerCode);
    this.billAmount = Objects.requireNonNull(billAmount);
    this.feeAmount = Objects.requireNonNull(feeAmount);
    this.totalAmount = Objects.requireNonNull(totalAmount);
    this.status = Objects.requireNonNull(status);
    this.createdAt = Objects.requireNonNull(createdAt);

    if (requeryAttemptCount < 0) {
        throw new IllegalArgumentException("requeryAttemptCount cannot be negative");
    }

    this.requeryAttemptCount = requeryAttemptCount;
    this.histories.addAll(Objects.requireNonNull(histories));
}

public static Payment reconstitute(
        String reference,
        String idempotencyKey,
        String customerId,
        String billerCode,
        Money billAmount,
        Money feeAmount,
        Money totalAmount,
        PaymentStatus status,
        int requeryAttemptCount,
        Instant createdAt,
        List<PaymentHistory> histories) {

    return new Payment(
            reference,
            idempotencyKey,
            customerId,
            billerCode,
            billAmount,
            feeAmount,
            totalAmount,
            status,
            requeryAttemptCount,
            createdAt,
            histories);
}








    public List<PaymentHistory> getHistories() {
    return List.copyOf(histories);
    }
    public String getReference() {
        return this.reference;
    }
    public String getIdempotencyKey() {
        return this.idempotencyKey;
    }
    public Money getBillAmount() {
        return this.billAmount;
    }
    public Money getFeeAmount() {
        return this.feeAmount;
    }

    public Money getTotalAmount() {
        return this.totalAmount;
    }
    public PaymentStatus getStatus() {
        return this.status;
    }

    public int getRequeryAttemptCount() {
        return this.requeryAttemptCount;
    }
    public Instant getCreatedAt() {
        return this.createdAt;
    }


public String getCustomerId() {
    return this.customerId;
}

public String getBillerCode() {
    return this.billerCode;
}


}
