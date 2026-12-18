package com.paylink.fraud.domain;

import com.paylink.fraud.application.ports.AccountBlockPort;

/** Rejects payments from a blocked account (support block or unexpired velocity block). */
public class AccountBlockedRule extends FraudRule {

    private final AccountBlockPort blocks;

    public AccountBlockedRule(AccountBlockPort blocks) {
        this.blocks = blocks;
    }

    @Override
    protected FraudDecision evaluate(FraudCheckRequest request) {
        if (blocks.isBlocked(request.accountId(), request.now())) {
            return FraudDecision.reject(FraudReason.ACCOUNT_BLOCKED, "The account is blocked");
        }
        return FraudDecision.approve();
    }
}
