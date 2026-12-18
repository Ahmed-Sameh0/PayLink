package com.paylink.payment.presentation.controller;

import java.util.UUID;

import com.paylink.payment.application.payment.ApproveRefund;
import com.paylink.payment.presentation.dto.RefundApprovalResponse;
import com.paylink.shared.security.AuthenticatedCaller;
import com.paylink.accounts.application.exception.NotAuthorizedException;
import com.paylink.accounts.domain.AccountRole;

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
            @RequestAttribute("authenticatedCaller") AuthenticatedCaller caller,
            @PathVariable UUID refundRequestId) {
        if (caller.role() != AccountRole.SUPPORT && caller.role() != AccountRole.ADMIN) {
            throw new NotAuthorizedException("Only support or administrators can approve refunds");
        }

        var refundRequest = approveRefund.execute(refundRequestId);

        return ResponseEntity.ok(
                RefundApprovalResponse.from(refundRequest));
    }
}