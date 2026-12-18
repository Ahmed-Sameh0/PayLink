package com.paylink.fraud.domain;

import java.math.BigDecimal;
import java.time.Instant;

import com.paylink.fraud.application.ports.PaymentActivityPort;
import com.paylink.shared.domain.VerificationLevel;

/** Today's payments plus this one must not exceed the daily limit of the account's level. */
public class DailyLimitRule extends FraudRule {

    private final FraudLimits limits;
    private final PaymentActivityPort activity;

    public DailyLimitRule(FraudLimits limits, PaymentActivityPort activity) {
        this.limits = limits;
        this.activity = activity;
    }

    @Override
    protected FraudDecision evaluate(FraudCheckRequest request) {
        BigDecimal dailyLimit = request.level() == VerificationLevel.VERIFIED
                ? limits.verifiedDailyLimit()
                : limits.basicDailyLimit();

        Instant startOfDay = request.now()
                .atZone(limits.businessZone())
                .toLocalDate()
                .atStartOfDay(limits.businessZone())
                .toInstant();

        BigDecimal alreadyPaid = activity.totalPaidSince(request.accountId(), startOfDay).getAmount();
        BigDecimal afterThisPayment = alreadyPaid.add(request.amount().getAmount());

        if (afterThisPayment.compareTo(dailyLimit) > 0) {
            return FraudDecision.reject(FraudReason.DAILY_LIMIT_EXCEEDED,
                    "Daily limit of " + dailyLimit + " EGP would be exceeded");
        }
        return FraudDecision.approve();
    }
}
