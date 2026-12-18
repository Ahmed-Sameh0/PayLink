package com.paylink.payment.infrastructure.persistence.repository;

import com.paylink.payment.infrastructure.persistence.entity.RefundRequestEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataRefundRequestRepository
        extends JpaRepository<RefundRequestEntity, UUID> {
}