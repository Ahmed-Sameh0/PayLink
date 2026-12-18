package com.paylink.fees.application;

public class FeeRuleNotFoundException extends RuntimeException {

    public FeeRuleNotFoundException(String billerCode) {
        super("No fee rule configured for biller " + billerCode);
    }
}
