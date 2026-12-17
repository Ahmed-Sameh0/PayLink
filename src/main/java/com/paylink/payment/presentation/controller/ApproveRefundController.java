package com.paylink.payment.presentation.controller;

import java.util.UUID;

import com.paylink.payment.application.payment.ApproveRefund;
import com.paylink.payment.presentation.dto.RefundApprovalResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/refunds")
public class ApproveRefundController {

    private final ApproveRefund approveRefund;

    public ApproveRefundController(ApproveRefund approveRefund) {
        this.approveRefund = approveRefund;
    }

    @PostMapping("/{refundRequestId}/approve")
    public ResponseEntity<RefundApprovalResponse> approve(
            @PathVariable UUID refundRequestId) {

        var refundRequest = approveRefund.execute(refundRequestId);

        return ResponseEntity.ok(
                RefundApprovalResponse.from(refundRequest));
    }
}