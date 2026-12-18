package com.paylink.catalog.domain;

/** The request does not fit the catalog (missing field, amount out of range, disabled). */
public class InvalidBillerRequestException extends RuntimeException {

    private final String code;

    public InvalidBillerRequestException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
