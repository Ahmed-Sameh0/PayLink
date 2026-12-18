package com.paylink.payment.application.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.TopUpNetCallbackRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReceiveTopUpNetCallbackTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private TopUpNetCallbackRepository callbackRepository;

    @Mock
    private WalletPort walletPort;

    @Mock
    private RefundFailedPayment refundFailedPayment;

    private ReceiveTopUpNetCallback useCase;

    private static final String EVENT_ID = "EVENT-001";
    private static final String PAYMENT_REFERENCE = "PAY-001";
    private static final String CUSTOMER_ID = "CUST-001";
    private static final String BILLER_CODE = "TOPUPNET";

    @BeforeEach
    void setUp() {
        useCase = new ReceiveTopUpNetCallback(
                paymentRepository,
                callbackRepository,
                walletPort,
                refundFailedPayment
        );
    }

    // --------------------------------------------------
    // SUCCESS CALLBACK
    // --------------------------------------------------

    @Test
    void shouldMarkPaymentAsCompletedWhenSuccessCallbackReceived() {
        Payment payment = createPayment(PaymentStatus.SENT_TO_BILLER);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));
        when(walletPort.captureFunds(PAYMENT_REFERENCE, payment.getTotalAmount()))
                .thenReturn(true);

        useCase.execute(
                EVENT_ID,
                PAYMENT_REFERENCE,
                TopUpNetCallbackResult.SUCCESS
        );

        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());

        verify(walletPort).captureFunds(PAYMENT_REFERENCE, payment.getTotalAmount());
        verify(paymentRepository).save(payment);
        verify(callbackRepository).markAsProcessed(EVENT_ID);
        verifyNoInteractions(refundFailedPayment);
    }

    @Test
    void shouldMarkUnknownPaymentAsCompletedWhenSuccessCallbackReceived() {
        Payment payment = createPayment(PaymentStatus.UNKNOWN);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));
        when(walletPort.captureFunds(PAYMENT_REFERENCE, payment.getTotalAmount()))
                .thenReturn(true);

        useCase.execute(
                EVENT_ID,
                PAYMENT_REFERENCE,
                TopUpNetCallbackResult.SUCCESS
        );

        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());

        verify(walletPort).captureFunds(PAYMENT_REFERENCE, payment.getTotalAmount());
        verify(paymentRepository).save(payment);
        verify(callbackRepository).markAsProcessed(EVENT_ID);
        verifyNoInteractions(refundFailedPayment);
    }

    @Test
    void shouldNotCompleteOrMarkProcessedWhenCaptureFundsFails() {
        Payment payment = createPayment(PaymentStatus.SENT_TO_BILLER);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));
        when(walletPort.captureFunds(PAYMENT_REFERENCE, payment.getTotalAmount()))
                .thenReturn(false);

        assertThrows(
                IllegalStateException.class,
                () -> useCase.execute(
                        EVENT_ID,
                        PAYMENT_REFERENCE,
                        TopUpNetCallbackResult.SUCCESS
                )
        );

        assertEquals(PaymentStatus.SENT_TO_BILLER, payment.getStatus());
        verify(paymentRepository, never()).save(any());
        verify(callbackRepository, never()).markAsProcessed(anyString());
        verifyNoInteractions(refundFailedPayment);
    }

    // --------------------------------------------------
    // FAILED CALLBACK
    // --------------------------------------------------

    @Test
    void shouldMarkPaymentAsFailedAndTriggerRefundWhenFailureCallbackReceived() {
        Payment payment = createPayment(PaymentStatus.SENT_TO_BILLER);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));

        useCase.execute(
                EVENT_ID,
                PAYMENT_REFERENCE,
                TopUpNetCallbackResult.FAILED
        );

        assertEquals(PaymentStatus.FAILED, payment.getStatus());

        verify(paymentRepository).save(payment);
        verify(refundFailedPayment).execute(PAYMENT_REFERENCE);
        verify(callbackRepository).markAsProcessed(EVENT_ID);
        verifyNoInteractions(walletPort);
    }

    @Test
    void shouldMarkUnknownPaymentAsFailedAndTriggerRefund() {
        Payment payment = createPayment(PaymentStatus.UNKNOWN);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));

        useCase.execute(
                EVENT_ID,
                PAYMENT_REFERENCE,
                TopUpNetCallbackResult.FAILED
        );

        assertEquals(PaymentStatus.FAILED, payment.getStatus());

        verify(paymentRepository).save(payment);
        verify(refundFailedPayment).execute(PAYMENT_REFERENCE);
        verify(callbackRepository).markAsProcessed(EVENT_ID);
        verifyNoInteractions(walletPort);
    }

    @Test
    void shouldRetryRefundWhenPaymentIsAlreadyFailed() {
        Payment payment = createPayment(PaymentStatus.FAILED);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));

        useCase.execute(
                EVENT_ID,
                PAYMENT_REFERENCE,
                TopUpNetCallbackResult.FAILED
        );

        assertEquals(PaymentStatus.FAILED, payment.getStatus());

        verify(refundFailedPayment).execute(PAYMENT_REFERENCE);
        verify(callbackRepository).markAsProcessed(EVENT_ID);
        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(walletPort);
    }

    // --------------------------------------------------
    // DUPLICATE CALLBACK
    // --------------------------------------------------

    @Test
    void shouldIgnoreDuplicateCallback() {
        when(callbackRepository.existsByEventId(EVENT_ID))
                .thenReturn(true);

        useCase.execute(
                EVENT_ID,
                PAYMENT_REFERENCE,
                TopUpNetCallbackResult.SUCCESS
        );

        verify(callbackRepository).existsByEventId(EVENT_ID);
        verifyNoInteractions(paymentRepository);
        verifyNoInteractions(walletPort);
        verifyNoInteractions(refundFailedPayment);
        verify(callbackRepository, never()).markAsProcessed(anyString());
    }

    // --------------------------------------------------
    // PAYMENT NOT FOUND
    // --------------------------------------------------

    @Test
    void shouldThrowExceptionWhenPaymentDoesNotExist() {
        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> useCase.execute(
                        EVENT_ID,
                        PAYMENT_REFERENCE,
                        TopUpNetCallbackResult.SUCCESS
                )
        );

        verify(callbackRepository, never()).markAsProcessed(anyString());
        verifyNoInteractions(walletPort);
        verifyNoInteractions(refundFailedPayment);
    }

    // --------------------------------------------------
    // INVALID PAYMENT STATES
    // --------------------------------------------------

    @Test
    void shouldRejectCallbackWhenPaymentIsInitiated() {
        assertInvalidState(PaymentStatus.INITIATED);
    }

    @Test
    void shouldRejectCallbackWhenPaymentIsFundsHeld() {
        assertInvalidState(PaymentStatus.FUNDS_HELD);
    }

    @Test
    void shouldRejectCallbackWhenPaymentIsRejected() {
        assertInvalidState(PaymentStatus.REJECTED);
    }

    // --------------------------------------------------
    // CONFLICTING CALLBACK RESULTS
    // --------------------------------------------------

    @Test
    void shouldRejectFailureCallbackWhenPaymentIsAlreadyCompleted() {
        Payment payment = createPayment(PaymentStatus.COMPLETED);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));

        assertThrows(
                IllegalStateException.class,
                () -> useCase.execute(
                        EVENT_ID,
                        PAYMENT_REFERENCE,
                        TopUpNetCallbackResult.FAILED
                )
        );

        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        verify(paymentRepository, never()).save(any());
        verify(callbackRepository, never()).markAsProcessed(anyString());
        verifyNoInteractions(walletPort);
        verifyNoInteractions(refundFailedPayment);
    }

    @Test
    void shouldRejectSuccessCallbackWhenPaymentIsAlreadyFailed() {
        Payment payment = createPayment(PaymentStatus.FAILED);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));

        assertThrows(
                IllegalStateException.class,
                () -> useCase.execute(
                        EVENT_ID,
                        PAYMENT_REFERENCE,
                        TopUpNetCallbackResult.SUCCESS
                )
        );

        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        verify(refundFailedPayment, never()).execute(anyString());
        verify(callbackRepository, never()).markAsProcessed(anyString());
        verifyNoInteractions(walletPort);
    }

    @Test
    void shouldAcceptFailureCallbackWhenPaymentIsAlreadyRefunded() {
        Payment payment = createPayment(PaymentStatus.REFUNDED);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));

        useCase.execute(
                EVENT_ID,
                PAYMENT_REFERENCE,
                TopUpNetCallbackResult.FAILED
        );

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(walletPort);
        verifyNoInteractions(refundFailedPayment);
        verify(callbackRepository).markAsProcessed(EVENT_ID);
    }

    @Test
    void shouldRejectSuccessCallbackWhenPaymentIsAlreadyRefunded() {
        Payment payment = createPayment(PaymentStatus.REFUNDED);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));

        assertThrows(
                IllegalStateException.class,
                () -> useCase.execute(
                        EVENT_ID,
                        PAYMENT_REFERENCE,
                        TopUpNetCallbackResult.SUCCESS
                )
        );

        verify(callbackRepository, never()).markAsProcessed(anyString());
        verifyNoInteractions(walletPort);
        verifyNoInteractions(refundFailedPayment);
    }

    // --------------------------------------------------
    // VALIDATION
    // --------------------------------------------------

    @Test
    void shouldRejectNullEventId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> useCase.execute(
                        null,
                        PAYMENT_REFERENCE,
                        TopUpNetCallbackResult.SUCCESS
                )
        );

        verifyNoInteractions(
                paymentRepository,
                callbackRepository,
                walletPort,
                refundFailedPayment
        );
    }

    @Test
    void shouldRejectBlankEventId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> useCase.execute(
                        "   ",
                        PAYMENT_REFERENCE,
                        TopUpNetCallbackResult.SUCCESS
                )
        );

        verifyNoInteractions(
                paymentRepository,
                callbackRepository,
                walletPort,
                refundFailedPayment
        );
    }

    @Test
    void shouldRejectNullPaymentReference() {
        assertThrows(
                IllegalArgumentException.class,
                () -> useCase.execute(
                        EVENT_ID,
                        null,
                        TopUpNetCallbackResult.SUCCESS
                )
        );

        verifyNoInteractions(
                paymentRepository,
                callbackRepository,
                walletPort,
                refundFailedPayment
        );
    }

    @Test
    void shouldRejectBlankPaymentReference() {
        assertThrows(
                IllegalArgumentException.class,
                () -> useCase.execute(
                        EVENT_ID,
                        "   ",
                        TopUpNetCallbackResult.SUCCESS
                )
        );

        verifyNoInteractions(
                paymentRepository,
                callbackRepository,
                walletPort,
                refundFailedPayment
        );
    }

    @Test
    void shouldRejectNullCallbackResult() {
        assertThrows(
                NullPointerException.class,
                () -> useCase.execute(
                        EVENT_ID,
                        PAYMENT_REFERENCE,
                        null
                )
        );

        verifyNoInteractions(
                paymentRepository,
                callbackRepository,
                walletPort,
                refundFailedPayment
        );
    }

    // --------------------------------------------------
    // REFUND FAILURE
    // --------------------------------------------------

    @Test
    void shouldNotMarkCallbackAsProcessedWhenRefundFails() {
        Payment payment = createPayment(PaymentStatus.SENT_TO_BILLER);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));

        doThrow(new IllegalStateException("Wallet release failed"))
                .when(refundFailedPayment)
                .execute(PAYMENT_REFERENCE);

        assertThrows(
                IllegalStateException.class,
                () -> useCase.execute(
                        EVENT_ID,
                        PAYMENT_REFERENCE,
                        TopUpNetCallbackResult.FAILED
                )
        );

        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        verify(paymentRepository).save(payment);
        verify(refundFailedPayment).execute(PAYMENT_REFERENCE);
        verify(callbackRepository, never()).markAsProcessed(anyString());
        verifyNoInteractions(walletPort);
    }

    // --------------------------------------------------
    // EXECUTION ORDER
    // --------------------------------------------------

    @Test
    void shouldSavePaymentBeforeRefundAndMarkCallbackProcessedLast() {
        Payment payment = createPayment(PaymentStatus.SENT_TO_BILLER);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));

        useCase.execute(
                EVENT_ID,
                PAYMENT_REFERENCE,
                TopUpNetCallbackResult.FAILED
        );

        InOrder inOrder = inOrder(
                paymentRepository,
                refundFailedPayment,
                callbackRepository
        );

        inOrder.verify(paymentRepository).save(payment);
        inOrder.verify(refundFailedPayment).execute(PAYMENT_REFERENCE);
        inOrder.verify(callbackRepository).markAsProcessed(EVENT_ID);
        verifyNoInteractions(walletPort);
    }

    // --------------------------------------------------
    // HELPERS
    // --------------------------------------------------

    private void assertInvalidState(PaymentStatus status) {
        Payment payment = createPayment(status);

        when(paymentRepository.findByReference(PAYMENT_REFERENCE))
                .thenReturn(Optional.of(payment));

        assertThrows(
                IllegalStateException.class,
                () -> useCase.execute(
                        EVENT_ID,
                        PAYMENT_REFERENCE,
                        TopUpNetCallbackResult.SUCCESS
                )
        );

        assertEquals(status, payment.getStatus());
        verify(paymentRepository, never()).save(any());
        verify(callbackRepository, never()).markAsProcessed(anyString());
        verifyNoInteractions(walletPort);
        verifyNoInteractions(refundFailedPayment);
    }

    private Payment createPayment(PaymentStatus targetStatus) {
        Money billAmount = new Money(new BigDecimal("100.00"), "EGP");
        Money feeAmount = new Money(new BigDecimal("5.00"), "EGP");
        Money totalAmount = new Money(new BigDecimal("105.00"), "EGP");

        Payment payment = new Payment(
                PAYMENT_REFERENCE,
                "IDEMP-001",
                CUSTOMER_ID,
                BILLER_CODE,
                billAmount,
                feeAmount,
                totalAmount
        );

        switch (targetStatus) {
            case INITIATED:
                break;
            case FUNDS_HELD:
                payment.markAsFundsHeld("Test");
                break;
            case SENT_TO_BILLER:
                payment.markAsFundsHeld("Test");
                payment.markAsSentToBiller("Test");
                break;
            case UNKNOWN:
                payment.markAsFundsHeld("Test");
                payment.markAsSentToBiller("Test");
                payment.markAsUnknown("Test");
                break;
            case FAILED:
                payment.markAsFundsHeld("Test");
                payment.markAsSentToBiller("Test");
                payment.markAsFailed("Test");
                break;
            case COMPLETED:
                payment.markAsFundsHeld("Test");
                payment.markAsSentToBiller("Test");
                payment.markAsCompleted("Test");
                break;
            case REFUNDED:
                payment.markAsFundsHeld("Test");
                payment.markAsSentToBiller("Test");
                payment.markAsFailed("Test");
                payment.markAsRefunded("Test");
                break;
            case REJECTED:
                payment.markAsRejected("Test");
                break;
            default:
                throw new IllegalArgumentException("Unsupported test status: " + targetStatus);
        }

        return payment;
    }
}