package com.paylink.catalog.application;

public class BillerNotFoundException extends RuntimeException {

    public BillerNotFoundException(String code) {
        super("Biller not found: " + code);
    }
}
