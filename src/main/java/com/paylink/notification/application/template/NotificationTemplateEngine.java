package com.paylink.notification.application.template;

import com.paylink.notification.application.event.PaymentNotificationEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public class NotificationTemplateEngine {

    public NotificationTemplate render(PaymentNotificationEvent event) {
        Objects.requireNonNull(event, "event must not be null");
        String ref = event.paymentReference();
        String biller = event.billerName();

        return switch (event.eventType()) {
            case PAYMENT_COMPLETED -> new NotificationTemplate(
                    "Payment Completed - " + ref,
                    "Your payment of " + formatMoney(event.amount())
                            + " to " + biller
                            + " (fee: " + formatMoney(event.fee())
                            + ", total: " + formatMoney(event.total())
                            + ") succeeded. Ref: " + ref);
            case PAYMENT_FAILED -> {
                String reason = (event.failureReason() == null || event.failureReason().isBlank())
                        ? "Biller rejected the payment"
                        : event.failureReason();
                yield new NotificationTemplate(
                        "Payment Failed - " + ref,
                        "Your payment of " + formatMoney(event.amount())
                                + " to " + biller
                                + " failed. Reason: " + reason
                                + ". Any held amount is being released. Ref: " + ref);
            }
            case PAYMENT_PROCESSING -> new NotificationTemplate(
                    "Payment Being Processed - " + ref,
                    "Your payment of " + formatMoney(event.amount())
                            + " to " + biller
                            + " is being processed. Your amount of " + formatMoney(event.total())
                            + " remains held until confirmation. Ref: " + ref);
            case PAYMENT_REFUNDED -> new NotificationTemplate(
                    "Payment Refunded - " + ref,
                    "Your payment of " + formatMoney(event.total())
                            + " for " + biller
                            + " has been refunded to your wallet. Ref: " + ref);
        };
    }

    private String formatMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString() + " EGP";
    }
}