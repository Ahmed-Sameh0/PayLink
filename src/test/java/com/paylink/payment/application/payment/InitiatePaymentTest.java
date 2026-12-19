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
    private final String customerId = "CUST-100";
    private final String billerCode = "ELECTROCO";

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

    @Test
    void shouldCreateAndSavePaymentWhenKeyDoesNotExist() {
        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.empty());

        Payment result = initiatePayment.execute(
                reference, idempotencyKey, customerId, billerCode,
                billAmount, feeAmount, totalAmount);

        assertNotNull(result);
        assertEquals(reference, result.getReference());
        assertEquals(idempotencyKey, result.getIdempotencyKey());
        assertEquals(customerId, result.getCustomerId());
        assertEquals(billerCode, result.getBillerCode());
        assertEquals("INITIATED", result.getStatus().name());

        verify(paymentRepository).findByIdempotencyKey(idempotencyKey);
        verify(paymentRepository).save(result);
    }

    @Test
    void shouldReturnExistingPaymentWhenKeyAndDataAreSame() {
        Payment existingPayment = new Payment(
                reference, idempotencyKey, customerId, billerCode,
                new Money(new BigDecimal("100"), "EGP"),
                new Money(new BigDecimal("5"), "EGP"),
                new Money(new BigDecimal("105"), "EGP"));

        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingPayment));

        Payment result = initiatePayment.execute(
                reference, idempotencyKey, customerId, billerCode,
                billAmount, feeAmount, totalAmount);

        assertSame(existingPayment, result);
        verify(paymentRepository).findByIdempotencyKey(idempotencyKey);
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void shouldThrowExceptionWhenReferenceIsDifferent() {
        Payment existingPayment = new Payment(
                "REF-OLD", idempotencyKey, customerId, billerCode,
                billAmount, feeAmount, totalAmount);

        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingPayment));

        assertThrows(IdempotencyConflictException.class, () ->
                initiatePayment.execute(
                        reference, idempotencyKey, customerId, billerCode,
                        billAmount, feeAmount, totalAmount));

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void shouldThrowExceptionWhenBillAmountIsDifferent() {
        Payment existingPayment = new Payment(
                reference, idempotencyKey, customerId, billerCode,
                billAmount, feeAmount, totalAmount);

        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingPayment));

        assertThrows(IdempotencyConflictException.class, () ->
                initiatePayment.execute(
                        reference, idempotencyKey, customerId, billerCode,
                        new Money(new BigDecimal("200"), "EGP"),
                        feeAmount,
                        new Money(new BigDecimal("205"), "EGP")));

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void shouldThrowExceptionWhenFeeAmountIsDifferent() {
        Payment existingPayment = new Payment(
                reference, idempotencyKey, customerId, billerCode,
                billAmount, feeAmount, totalAmount);

        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingPayment));

        assertThrows(IdempotencyConflictException.class, () ->
                initiatePayment.execute(
                        reference, idempotencyKey, customerId, billerCode,
                        billAmount,
                        new Money(new BigDecimal("10"), "EGP"),
                        new Money(new BigDecimal("110"), "EGP")));

        verify(paymentRepository, never()).save(any(Payment.class));
    }
}