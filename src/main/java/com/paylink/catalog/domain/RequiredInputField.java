package com.paylink.catalog.domain;

import java.util.Objects;

/** An input the customer must give for a service, for example meter number or phone number. */
public record RequiredInputField(String name, FieldType dataType, boolean required) {

    public RequiredInputField {
        Objects.requireNonNull(name, "name cannot be null");
        Objects.requireNonNull(dataType, "dataType cannot be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("field name cannot be blank");
        }
    }
}
