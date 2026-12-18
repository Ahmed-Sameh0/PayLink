package com.paylink.notification.application.ports;

import com.paylink.notification.application.event.PaymentNotificationEvent;

public interface PaymentEventObserver {

    void onPaymentEvent(PaymentNotificationEvent event);
}