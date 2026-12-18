package com.paylink.payment.infrastructure.persistence.repository;

import com.paylink.payment.infrastructure.persistence.entity.ProcessedCallbackEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataProcessedCallbackRepository
        extends JpaRepository<ProcessedCallbackEntity, String> {
}