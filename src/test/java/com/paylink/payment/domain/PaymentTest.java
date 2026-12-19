package com.paylink.payment.domain;

import com.paylink.shared.domain.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {

    private static final String CUSTOMER_ID = "CUST-001";
    private static final String BILLER_CODE = "ELECTROCO";

    private Money money(String amount) {
        return new Money(new BigDecimal(amount), "EGP");
    }

    private Payment createPayment() {
        return new Payment(
                "PAY-001",
                "IDEMP-001",
                CUSTOMER_ID,
                BILLER_CODE,
                money("100"),
                money("10"),
                money("110")
        );
    }

    @Test
    void shouldCreatePaymentWithValidValues() {
        Payment payment = createPayment();

        assertEquals("PAY-001", payment.getReference());
        assertEquals("IDEMP-001", payment.getIdempotencyKey());
        assertEquals(CUSTOMER_ID, payment.getCustomerId());
        assertEquals(BILLER_CODE, payment.getBillerCode());
        assertEquals(money("100").getAmount(), payment.getBillAmount().getAmount());
        assertEquals(money("10").getAmount(), payment.getFeeAmount().getAmount());
        assertEquals(money("110").getAmount(), payment.getTotalAmount().getAmount());
        assertEquals(PaymentStatus.INITIATED, payment.getStatus());
        assertEquals(0, payment.getRequeryAttemptCount());
        assertNotNull(payment.getCreatedAt());
        assertTrue(payment.getHistories().isEmpty());
    }

    @Test
    void shouldThrowExceptionWhenReferenceIsNull() {
        assertThrows(NullPointerException.class, () ->
                new Payment(null, "IDEMP-001", CUSTOMER_ID, BILLER_CODE,
                        money("100"), money("10"), money("110"))
        );
    }

    @Test
    void shouldThrowExceptionWhenIdempotencyKeyIsNull() {
        assertThrows(NullPointerException.class, () ->
                new Payment("PAY-001", null, CUSTOMER_ID, BILLER_CODE,
                        money("100"), money("10"), money("110"))
        );
    }

    @Test
    void shouldThrowExceptionWhenCustomerIdIsNull() {
        assertThrows(NullPointerException.class, () ->
                new Payment("PAY-001", "IDEMP-001", null, BILLER_CODE,
                        money("100"), money("10"), money("110"))
        );
    }

    @Test
    void shouldThrowExceptionWhenBillerCodeIsNull() {
        assertThrows(NullPointerException.class, () ->
                new Payment("PAY-001", "IDEMP-001", CUSTOMER_ID, null,
                        money("100"), money("10"), money("110"))
        );
    }

    @Test
    void shouldThrowExceptionWhenBillAmountIsNull() {
        assertThrows(NullPointerException.class, () ->
                new Payment("PAY-001", "IDEMP-001", CUSTOMER_ID, BILLER_CODE,
                        null, money("10"), money("110"))
        );
    }

    @Test
    void shouldThrowExceptionWhenFeeAmountIsNull() {
        assertThrows(NullPointerException.class, () ->
                new Payment("PAY-001", "IDEMP-001", CUSTOMER_ID, BILLER_CODE,
                        money("100"), null, money("110"))
        );
    }

    @Test
    void shouldThrowExceptionWhenTotalAmountIsNull() {
        assertThrows(NullPointerException.class, () ->
                new Payment("PAY-001", "IDEMP-001", CUSTOMER_ID, BILLER_CODE,
                        money("100"), money("10"), null)
        );
    }

    @Test
    void shouldRejectBlankReference() {
        assertThrows(IllegalArgumentException.class, () ->
                new Payment(" ", "IDEMP-001", CUSTOMER_ID, BILLER_CODE,
                        money("100"), money("10"), money("110"))
        );
    }

    @Test
    void shouldRejectBlankIdempotencyKey() {
        assertThrows(IllegalArgumentException.class, () ->
                new Payment("PAY-001", " ", CUSTOMER_ID, BILLER_CODE,
                        money("100"), money("10"), money("110"))
        );
    }

    @Test
    void shouldRejectBlankCustomerId() {
        assertThrows(IllegalArgumentException.class, () ->
                new Payment("PAY-001", "IDEMP-001", " ", BILLER_CODE,
                        money("100"), money("10"), money("110"))
        );
    }

    @Test
    void shouldRejectBlankBillerCode() {
        assertThrows(IllegalArgumentException.class, () ->
                new Payment("PAY-001", "IDEMP-001", CUSTOMER_ID, " ",
                        money("100"), money("10"), money("110"))
        );
    }

    @Test
    void shouldRejectDifferentCurrencies() {
        Money usd = new Money(new BigDecimal("100"), "USD");

        assertThrows(IllegalArgumentException.class, () ->
                new Payment("PAY-001", "IDEMP-001", CUSTOMER_ID, BILLER_CODE,
                        usd, money("10"), money("110"))
        );
    }

    @Test
    void shouldRejectIncorrectTotalAmount() {
        assertThrows(IllegalArgumentException.class, () ->
                new Payment("PAY-001", "IDEMP-001", CUSTOMER_ID, BILLER_CODE,
                        money("100"), money("10"), money("120"))
        );
    }

    @Test
    void shouldTransitionFromInitiatedToFundsHeld() {
        Payment payment = createPayment();
        payment.markAsFundsHeld("Funds reserved");

        assertEquals(PaymentStatus.FUNDS_HELD, payment.getStatus());
        assertEquals(1, payment.getHistories().size());
        assertEquals(PaymentStatus.INITIATED, payment.getHistories().get(0).getFromStatus());
        assertEquals(PaymentStatus.FUNDS_HELD, payment.getHistories().get(0).getToStatus());
    }

    @Test
    void shouldTransitionFromInitiatedToRejected() {
        Payment payment = createPayment();
        payment.markAsRejected("Payment rejected");
        assertEquals(PaymentStatus.REJECTED, payment.getStatus());
    }

    @Test
    void shouldRejectInvalidTransitionFromInitiatedToCompleted() {
        Payment payment = createPayment();
        assertThrows(IllegalStateException.class, () -> payment.markAsCompleted("Completed"));
    }

    @Test
    void shouldRejectInvalidTransitionFromInitiatedToFundsHeldAgain() {
        Payment payment = createPayment();
        payment.markAsFundsHeld("Funds reserved");
        assertThrows(IllegalStateException.class, () -> payment.markAsFundsHeld("Reserve again"));
    }

    @Test
    void shouldCompletePaymentAfterSendingToBiller() {
        Payment payment = createPayment();
        payment.markAsFundsHeld("Funds reserved");
        payment.markAsSentToBiller("Sent to biller");
        payment.markAsCompleted("Biller confirmed");

        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertEquals(3, payment.getHistories().size());
    }

    @Test
    void shouldMarkPaymentAsUnknownAfterSendingToBiller() {
        Payment payment = createPayment();
        payment.markAsFundsHeld("Funds reserved");
        payment.markAsSentToBiller("Sent to biller");
        payment.markAsUnknown("Biller timeout");

        assertEquals(PaymentStatus.UNKNOWN, payment.getStatus());
    }

    @Test
    void shouldCompletePaymentFromUnknown() {
        Payment payment = createPayment();
        payment.markAsFundsHeld("Funds reserved");
        payment.markAsSentToBiller("Sent to biller");
        payment.markAsUnknown("Biller timeout");
        payment.markAsCompleted("Requery confirmed success");

        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
    }

    @Test
    void shouldFailPaymentFromUnknown() {
        Payment payment = createPayment();
        payment.markAsFundsHeld("Funds reserved");
        payment.markAsSentToBiller("Sent to biller");
        payment.markAsUnknown("Biller timeout");
        payment.markAsFailed("Requery confirmed failure");

        assertEquals(PaymentStatus.FAILED, payment.getStatus());
    }

    @Test
    void shouldRefundPaymentAfterFailure() {
        Payment payment = createPayment();
        payment.markAsFundsHeld("Funds reserved");
        payment.markAsSentToBiller("Sent to biller");
        payment.markAsFailed("Biller rejected payment");
        payment.markAsRefunded("Funds released");

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
    }

    @Test
    void shouldNotAllowTransitionFromCompleted() {
        Payment payment = createPayment();
        payment.markAsFundsHeld("Funds reserved");
        payment.markAsSentToBiller("Sent to biller");
        payment.markAsCompleted("Biller confirmed");

        assertThrows(IllegalStateException.class, () ->
                payment.markAsFailed("Try to fail completed payment")
        );
    }

    @Test
    void shouldReturnUnmodifiableHistoryList() {
        Payment payment = createPayment();
        payment.markAsFundsHeld("Funds reserved");

        List<PaymentHistory> histories = payment.getHistories();

        assertThrows(UnsupportedOperationException.class, () ->
                histories.add(new PaymentHistory(
                        PaymentStatus.INITIATED,
                        PaymentStatus.REJECTED,
                        "External modification"
                ))
        );
    }

    @Test
    void shouldIncrementRequeryAttemptCount() {
        Payment payment = createPayment();
        payment.recordRequeryAttempt();
        payment.recordRequeryAttempt();

        assertEquals(2, payment.getRequeryAttemptCount());
    }
}