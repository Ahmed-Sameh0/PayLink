
package com.paylink.payment.application.payment;

import com.paylink.payment.application.exception.IdempotencyConflictException;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.domain.Payment;
import com.paylink.shared.domain.Money;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InitiatePaymentTest {

    @Mock
    private PaymentRepository paymentRepository;

    private InitiatePayment initiatePayment;

    private final String reference = "REF-100";
    private final String idempotencyKey = "KEY-100";

    private Money billAmount;
    private Money feeAmount;
    private Money totalAmount;

    @BeforeEach
    void setUp() {
        initiatePayment = new InitiatePayment(paymentRepository);

        billAmount = new Money(new BigDecimal("100"), "EGP");
        feeAmount = new Money(new BigDecimal("5"), "EGP");
        totalAmount = new Money(new BigDecimal("105"), "EGP");
    }

    // Test 1: New payment should be created and saved.

    @Test
    void shouldCreateAndSavePaymentWhenKeyDoesNotExist() {

        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.empty());

        Payment result = initiatePayment.execute(
                reference,
                idempotencyKey,
                billAmount,
                feeAmount,
                totalAmount
        );

        assertNotNull(result);
        assertEquals(reference, result.getReference());
        assertEquals(idempotencyKey, result.getIdempotencyKey());
        assertEquals("INITIATED", result.getStatus().name());

        verify(paymentRepository).findByIdempotencyKey(idempotencyKey);
        verify(paymentRepository).save(result);
    }

    // Test 2: Same key and same data should return existing payment.

    @Test
    void shouldReturnExistingPaymentWhenKeyAndDataAreSame() {

        Payment existingPayment = new Payment(
                reference,
                idempotencyKey,
                new Money(new BigDecimal("100"), "EGP"),
                new Money(new BigDecimal("5"), "EGP"),
                new Money(new BigDecimal("105"), "EGP")
        );

        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingPayment));

        Payment result = initiatePayment.execute(
                reference,
                idempotencyKey,
                billAmount,
                feeAmount,
                totalAmount
        );

        assertSame(existingPayment, result);

        verify(paymentRepository).findByIdempotencyKey(idempotencyKey);
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    // Test 3: Same key but different reference should throw exception.

    @Test
    void shouldThrowExceptionWhenReferenceIsDifferent() {

        Payment existingPayment = new Payment(
                "REF-OLD",
                idempotencyKey,
                billAmount,
                feeAmount,
                totalAmount
        );

        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingPayment));

        assertThrows(
                IdempotencyConflictException.class,
                () -> initiatePayment.execute(
                        reference,
                        idempotencyKey,
                        billAmount,
                        feeAmount,
                        totalAmount
                )
        );

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    // Test 4: Same key but different bill amount should throw exception.

    @Test
    void shouldThrowExceptionWhenBillAmountIsDifferent() {

        Payment existingPayment = new Payment(
                reference,
                idempotencyKey,
                billAmount,
                feeAmount,
                totalAmount
        );

        Money differentBillAmount =
                new Money(new BigDecimal("200"), "EGP");

        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingPayment));

        assertThrows(
                IdempotencyConflictException.class,
                () -> initiatePayment.execute(
                        reference,
                        idempotencyKey,
                        differentBillAmount,
                        feeAmount,
                        new Money(new BigDecimal("205"), "EGP")
                )
        );

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    // Test 5: Same key but different fee should throw exception.

    @Test
    void shouldThrowExceptionWhenFeeAmountIsDifferent() {

        Payment existingPayment = new Payment(
                reference,
                idempotencyKey,
                billAmount,
                feeAmount,
                totalAmount
        );

        Money differentFee =
                new Money(new BigDecimal("10"), "EGP");

        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingPayment));

        assertThrows(
                IdempotencyConflictException.class,
                () -> initiatePayment.execute(
                        reference,
                        idempotencyKey,
                        billAmount,
                        differentFee,
                        new Money(new BigDecimal("110"), "EGP")
                )
        );

        verify(paymentRepository, never()).save(any(Payment.class));
    }
}
