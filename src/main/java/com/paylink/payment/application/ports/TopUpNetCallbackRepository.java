
package com.paylink.payment.application.ports;

public interface TopUpNetCallbackRepository {

    boolean existsByEventId(String eventId);

    void markAsProcessed(String eventId);
}
