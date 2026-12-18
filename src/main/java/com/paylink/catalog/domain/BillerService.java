package com.paylink.catalog.domain;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.paylink.shared.domain.Money;

/** One service of a biller (for example electricity bill) with its limits and required fields. */
public class BillerService {

    private final String serviceType;
    private Money minimumAmount;
    private Money maximumAmount;
    private final List<RequiredInputField> requiredFields;
    private boolean enabled = true;

    public BillerService(String serviceType, Money minimumAmount, Money maximumAmount,
            List<RequiredInputField> requiredFields) {
        Objects.requireNonNull(serviceType, "serviceType cannot be null");
        Objects.requireNonNull(requiredFields, "requiredFields cannot be null");
        if (serviceType.isBlank()) {
            throw new IllegalArgumentException("serviceType cannot be blank");
        }
        validateRange(minimumAmount, maximumAmount);
        this.serviceType = serviceType;
        this.minimumAmount = minimumAmount;
        this.maximumAmount = maximumAmount;
        this.requiredFields = List.copyOf(requiredFields);
    }

    private static void validateRange(Money min, Money max) {
        Objects.requireNonNull(min, "minimumAmount cannot be null");
        Objects.requireNonNull(max, "maximumAmount cannot be null");
        if (min.getAmount().compareTo(max.getAmount()) > 0) {
            throw new IllegalArgumentException("minimum amount cannot exceed maximum amount");
        }
    }

    public void changeLimits(Money min, Money max) {
        validateRange(min, max);
        this.minimumAmount = min;
        this.maximumAmount = max;
    }

    public void disable() {
        this.enabled = false;
    }

    public void enable() {
        this.enabled = true;
    }

    /** Checks required inputs and the amount range. Both bounds are inclusive. */
    public void validateRequest(Map<String, String> inputs, Money amount) {
        for (RequiredInputField field : requiredFields) {
            String value = inputs.get(field.name());
            boolean missing = value == null || value.isBlank();
            if (field.required() && missing) {
                throw new InvalidBillerRequestException("MISSING_FIELD",
                        "Missing required field: " + field.name());
            }
            if (!missing && field.dataType() == FieldType.NUMERIC && !value.chars().allMatch(Character::isDigit)) {
                throw new InvalidBillerRequestException("INVALID_FIELD",
                        "Field must be numeric: " + field.name());
            }
        }
        if (amount.getAmount().compareTo(minimumAmount.getAmount()) < 0
                || amount.getAmount().compareTo(maximumAmount.getAmount()) > 0) {
            throw new InvalidBillerRequestException("AMOUNT_OUT_OF_RANGE",
                    "Amount must be between " + minimumAmount.getAmount() + " and "
                            + maximumAmount.getAmount());
        }
    }

    public String getServiceType() {
        return serviceType;
    }

    public Money getMinimumAmount() {
        return minimumAmount;
    }

    public Money getMaximumAmount() {
        return maximumAmount;
    }

    public List<RequiredInputField> getRequiredFields() {
        return requiredFields;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
