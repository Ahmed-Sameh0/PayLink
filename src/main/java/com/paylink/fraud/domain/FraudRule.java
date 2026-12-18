package com.paylink.fraud.domain;

/**
 * Chain of Responsibility: each rule either rejects the payment or passes it on.
 * Adding a rule means writing one class and linking it; no other rule changes.
 */
public abstract class FraudRule {

    private FraudRule next;

    /** Links the next rule and returns it, so a chain can be written as a.linkWith(b).linkWith(c). */
    public FraudRule linkWith(FraudRule nextRule) {
        this.next = nextRule;
        return nextRule;
    }

    public final FraudDecision check(FraudCheckRequest request) {
        FraudDecision decision = evaluate(request);
        if (!decision.approved() || next == null) {
            return decision;
        }
        return next.check(request);
    }

    /** Returns FraudDecision.approve() to let the next rule run. */
    protected abstract FraudDecision evaluate(FraudCheckRequest request);
}
