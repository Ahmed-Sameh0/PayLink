package com.paylink.fraud.application;

import java.util.Objects;

import com.paylink.fraud.application.ports.AccountBlockPort;
import com.paylink.fraud.application.ports.PaymentActivityPort;
import com.paylink.fraud.domain.AccountBlockedRule;
import com.paylink.fraud.domain.AmountLimitRule;
import com.paylink.fraud.domain.DailyLimitRule;
import com.paylink.fraud.domain.FraudCheckRequest;
import com.paylink.fraud.domain.FraudDecision;
import com.paylink.fraud.domain.FraudLimits;
import com.paylink.fraud.domain.FraudRule;
import com.paylink.fraud.domain.VelocityRule;

/** Public interface of the Fraud Checks module: one call runs the whole chain. */
public class CheckFraud {

    private final FraudRule chain;

    public CheckFraud(FraudRule chain) {
        this.chain = Objects.requireNonNull(chain);
    }

    /** Standard order: blocked, amount limits, daily limit, velocity. */
    public static CheckFraud standard(FraudLimits limits, PaymentActivityPort activity,
            AccountBlockPort blocks) {
        FraudRule head = new AccountBlockedRule(blocks);
        head.linkWith(new AmountLimitRule(limits))
                .linkWith(new DailyLimitRule(limits, activity))
                .linkWith(new VelocityRule(limits, activity, blocks));
        return new CheckFraud(head);
    }

    public FraudDecision execute(FraudCheckRequest request) {
        return chain.check(request);
    }
}
