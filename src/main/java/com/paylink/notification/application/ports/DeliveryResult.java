package com.paylink.notification.application.ports;

public record DeliveryResult(boolean success, String errorMessage) {

    public static DeliveryResult ok() {
        return new DeliveryResult(true, null);
    }

    public static DeliveryResult failed(String reason) {
        return new DeliveryResult(
                false,
                (reason == null || reason.isBlank()) ? "Delivery failed" : reason);
    }
}