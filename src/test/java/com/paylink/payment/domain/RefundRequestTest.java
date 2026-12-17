
package com.paylink.payment.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RefundRequestTest {

    private RefundRequest createRefundRequest() {
        return new RefundRequest(
                "PAY-001",
                "CUST-001",
                "Customer requested a refund"
        );
    }

    // Constructor tests

    @Test
    void shouldCreateRefundRequestWithValidValues() {
        RefundRequest request = createRefundRequest();

        assertNotNull(request.getId());
        assertEquals("PAY-001", request.getPaymentReference());
        assertEquals("CUST-001", request.getCustomerId());
        assertEquals("Customer requested a refund", request.getReason());
        assertEquals(RefundRequestStatus.SUBMITTED, request.getStatus());
        assertNotNull(request.getRequestedAt());
        assertNull(request.getDecisionAt());
    }

    @Test
    void shouldGenerateUniqueIdsForDifferentRequests() {
        RefundRequest first = createRefundRequest();
        RefundRequest second = createRefundRequest();

        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void shouldThrowExceptionWhenPaymentReferenceIsNull() {
        assertThrows(NullPointerException.class, () ->
                new RefundRequest(null, "CUST-001", "Refund reason")
        );
    }

    @Test
    void shouldThrowExceptionWhenCustomerIdIsNull() {
        assertThrows(NullPointerException.class, () ->
                new RefundRequest("PAY-001", null, "Refund reason")
        );
    }

    @Test
    void shouldThrowExceptionWhenReasonIsNull() {
        assertThrows(NullPointerException.class, () ->
                new RefundRequest("PAY-001", "CUST-001", null)
        );
    }

    @Test
    void shouldRejectBlankFields() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () ->
                        new RefundRequest(" ", "CUST-001", "Reason")
                ),
                () -> assertThrows(IllegalArgumentException.class, () ->
                        new RefundRequest("PAY-001", " ", "Reason")
                ),
                () -> assertThrows(IllegalArgumentException.class, () ->
                        new RefundRequest("PAY-001", "CUST-001", " ")
                )
        );
    }

    // Status transition tests

    @Test
    void shouldMoveFromSubmittedToUnderReview() {
        RefundRequest request = createRefundRequest();

        request.markAsUnderReview();

        assertEquals(RefundRequestStatus.UNDER_REVIEW, request.getStatus());
        assertNull(request.getDecisionAt());
    }

    @Test
    void shouldApproveRefundRequestAfterReview() {
        RefundRequest request = createRefundRequest();

        request.markAsUnderReview();
        request.approve();

        assertEquals(RefundRequestStatus.APPROVED, request.getStatus());
        assertNotNull(request.getDecisionAt());
    }

    @Test
    void shouldRejectRefundRequestFromSubmitted() {
        RefundRequest request = createRefundRequest();

        request.reject();

        assertEquals(RefundRequestStatus.REJECTED, request.getStatus());
        assertNotNull(request.getDecisionAt());
    }

    @Test
    void shouldRejectRefundRequestFromUnderReview() {
        RefundRequest request = createRefundRequest();

        request.markAsUnderReview();
        request.reject();

        assertEquals(RefundRequestStatus.REJECTED, request.getStatus());
        assertNotNull(request.getDecisionAt());
    }

    // Invalid transition tests

    @Test
    void shouldNotApproveRequestBeforeReview() {
        RefundRequest request = createRefundRequest();

        assertThrows(IllegalStateException.class, request::approve);
    }

    @Test
    void shouldNotMoveToUnderReviewTwice() {
        RefundRequest request = createRefundRequest();

        request.markAsUnderReview();

        assertThrows(IllegalStateException.class,
                request::markAsUnderReview);
    }

    @Test
    void shouldNotApproveRejectedRequest() {
        RefundRequest request = createRefundRequest();

        request.reject();

        assertThrows(IllegalStateException.class, request::approve);
    }

    @Test
    void shouldNotRejectApprovedRequest() {
        RefundRequest request = createRefundRequest();

        request.markAsUnderReview();
        request.approve();

        assertThrows(IllegalStateException.class, request::reject);
    }

    @Test
    void shouldNotRejectRequestTwice() {
        RefundRequest request = createRefundRequest();

        request.reject();

        assertThrows(IllegalStateException.class, request::reject);
    }
}
