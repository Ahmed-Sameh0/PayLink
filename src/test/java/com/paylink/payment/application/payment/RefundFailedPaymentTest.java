package com.paylink.payment.application.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RefundFailedPaymentTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private WalletPort walletPort;

    @InjectMocks
    private RefundFailedPayment refundFailedPayment;

    private Payment failedPayment;

    @BeforeEach
    void setUp() {
        failedPayment = new Payment(
                "PAY-001",
                "IDEMP-001",
                "CUST-001",
                "ELECTROCO",
                new Money(new BigDecimal("100"), "EGP"),
                new Money(new BigDecimal("5"), "EGP"),
                new Money(new BigDecimal("105"), "EGP")
        );

        failedPayment.markAsFundsHeld("Funds successfully held");
        failedPayment.markAsSentToBiller("Payment sent to biller");
        failedPayment.markAsFailed("Biller payment failed");
    }

    @Test
    void execute_WhenPaymentIsFailedAndWalletReleaseSucceeds_ShouldRefundPayment() {
        when(paymentRepository.findByReference("PAY-001"))
                .thenReturn(Optional.of(failedPayment));

        when(walletPort.releaseFunds(
                "PAY-001",
                failedPayment.getTotalAmount()
        )).thenReturn(true);

        Payment result = refundFailedPayment.execute("PAY-001");

        assertEquals(PaymentStatus.REFUNDED, result.getStatus());

        verify(walletPort).releaseFunds(
                "PAY-001",
                failedPayment.getTotalAmount()
        );

        verify(paymentRepository).save(failedPayment);
    }

    @Test
    void execute_WhenPaymentDoesNotExist_ShouldThrowException() {
        when(paymentRepository.findByReference("PAY-001"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> refundFailedPayment.execute("PAY-001")
        );

        verifyNoInteractions(walletPort);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void execute_WhenPaymentIsNotFailed_ShouldThrowException() {
        Payment initiatedPayment = new Payment(
                "PAY-001",
                "IDEMP-001",
                "CUST-001",
                "ELECTROCO",
                new Money(new BigDecimal("100"), "EGP"),
                new Money(new BigDecimal("5"), "EGP"),
                new Money(new BigDecimal("105"), "EGP")
        );

        when(paymentRepository.findByReference("PAY-001"))
                .thenReturn(Optional.of(initiatedPayment));

        assertThrows(
                IllegalStateException.class,
                () -> refundFailedPayment.execute("PAY-001")
        );

        verifyNoInteractions(walletPort);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void execute_WhenWalletReleaseFails_ShouldNotRefundPayment() {
        when(paymentRepository.findByReference("PAY-001"))
                .thenReturn(Optional.of(failedPayment));

        when(walletPort.releaseFunds(
                "PAY-001",
                failedPayment.getTotalAmount()
        )).thenReturn(false);

        assertThrows(
                IllegalStateException.class,
                () -> refundFailedPayment.execute("PAY-001")
        );

        assertEquals(PaymentStatus.FAILED, failedPayment.getStatus());

        verify(walletPort).releaseFunds(
                "PAY-001",
                failedPayment.getTotalAmount()
        );

        verify(paymentRepository, never()).save(any());
    }
}