package com.paylink.fraud.domain;

import java.time.Instant;

import com.paylink.fraud.application.ports.AccountBlockPort;
import com.paylink.fraud.application.ports.PaymentActivityPort;

/**
 * More than N payments inside the window blocks the account. With N = 5, the 6th payment
 * inside 60 seconds is rejected and the account is blocked for 10 minutes.
 * Repeated requests with the same idempotency key must not reach this rule (the caller
 * checks idempotency first), so they never count twice.
 */
public class VelocityRule extends FraudRule {

    static final String SOURCE = "VELOCITY";

    private final FraudLimits limits;
    private final PaymentActivityPort activity;
    private final AccountBlockPort blocks;

    public VelocityRule(FraudLimits limits, PaymentActivityPort activity, AccountBlockPort blocks) {
        this.limits = limits;
        this.activity = activity;
        this.blocks = blocks;
    }

    @Override
    protected FraudDecision evaluate(FraudCheckRequest request) {
        Instant windowStart = request.now().minus(limits.velocityWindow());
        long recentPayments = activity.countStartedSince(request.accountId(), windowStart);

        if (recentPayments >= limits.velocityMaxPayments()) {
            Instant until = request.now().plus(limits.velocityBlockDuration());
            blocks.blockUntil(request.accountId(), SOURCE, until,
                    "More than " + limits.velocityMaxPayments() + " payments in "
                            + limits.velocityWindow().toSeconds() + " seconds");
            return FraudDecision.reject(FraudReason.ACCOUNT_BLOCKED,
                    "Too many payments. The account is blocked temporarily");
        }
        return FraudDecision.approve();
    }
}
