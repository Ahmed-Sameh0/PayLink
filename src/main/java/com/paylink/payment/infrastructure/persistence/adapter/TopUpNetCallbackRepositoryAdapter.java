package com.paylink.payment.infrastructure.persistence.adapter;

import com.paylink.payment.application.ports.TopUpNetCallbackRepository;
import com.paylink.payment.infrastructure.persistence.entity.ProcessedCallbackEntity;
import com.paylink.payment.infrastructure.persistence.repository.SpringDataProcessedCallbackRepository;
import java.time.Instant;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class TopUpNetCallbackRepositoryAdapter implements TopUpNetCallbackRepository {

    private final SpringDataProcessedCallbackRepository repository;

    public TopUpNetCallbackRepositoryAdapter(SpringDataProcessedCallbackRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEventId(String eventId) {
        return repository.existsById(eventId);
    }

    @Override
    public void markAsProcessed(String eventId) {
        if (!repository.existsById(eventId)) {
            repository.save(new ProcessedCallbackEntity(eventId, Instant.now()));
        }
    }
}