package com.paylink.payment.application.ports;

import java.util.Optional;
import java.util.UUID;
import com.paylink.payment.domain.RefundRequest;

public interface RefundRequestRepository {

    Optional<RefundRequest> findById(UUID id);

    void save(RefundRequest refundRequest);
}