
package com.paylink.payment.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class PaymentHistoryTest {

    @Test
    void shouldCreatePaymentHistoryWithValidValues() {
        PaymentHistory history = new PaymentHistory(
                PaymentStatus.INITIATED,
                PaymentStatus.FUNDS_HELD,
                "Funds reserved"
        );

        assertEquals(PaymentStatus.INITIATED, history.getFromStatus());
        assertEquals(PaymentStatus.FUNDS_HELD, history.getToStatus());
        assertEquals("Funds reserved", history.getReason());
        assertNotNull(history.getOccurredAt());
    }

    @Test
    void shouldThrowExceptionWhenFromStatusIsNull() {
        assertThrows(NullPointerException.class, () ->
                new PaymentHistory(
                        null,
                        PaymentStatus.FUNDS_HELD,
                        "Funds reserved"
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenToStatusIsNull() {
        assertThrows(NullPointerException.class, () ->
                new PaymentHistory(
                        PaymentStatus.INITIATED,
                        null,
                        "Funds reserved"
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenReasonIsNull() {
        assertThrows(NullPointerException.class, () ->
                new PaymentHistory(
                        PaymentStatus.INITIATED,
                        PaymentStatus.FUNDS_HELD,
                        null
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenReasonIsBlank() {
        assertThrows(IllegalArgumentException.class, () ->
                new PaymentHistory(
                        PaymentStatus.INITIATED,
                        PaymentStatus.FUNDS_HELD,
                        " "
                )
        );
    }

    @Test
    void shouldRecordOccurrenceTime() {
        Instant beforeCreation = Instant.now();

        PaymentHistory history = new PaymentHistory(
                PaymentStatus.INITIATED,
                PaymentStatus.FUNDS_HELD,
                "Funds reserved"
        );

        Instant afterCreation = Instant.now();

        assertFalse(history.getOccurredAt().isBefore(beforeCreation));
        assertFalse(history.getOccurredAt().isAfter(afterCreation));
    }
}
