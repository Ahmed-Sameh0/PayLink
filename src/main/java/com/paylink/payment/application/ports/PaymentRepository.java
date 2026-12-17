
package com.paylink.payment.application.ports;

import java.util.Optional;
import com.paylink.payment.domain.Payment;

public interface PaymentRepository {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);
    void save(Payment payment);
 Optional<Payment> findByReference(String reference);   
}
