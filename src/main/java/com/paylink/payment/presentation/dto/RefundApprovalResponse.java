package com.paylink.payment.presentation.dto;

import java.util.UUID;

import com.paylink.payment.domain.RefundRequest;

public record RefundApprovalResponse(
        UUID refundRequestId,
        String status
) {
    public static RefundApprovalResponse from(RefundRequest request) {
        return new RefundApprovalResponse(
                request.getId(),
                request.getStatus().name()
        );
    }
}