package com.paylink.payment.infrastructure.persistence.adapter;

import com.paylink.payment.application.ports.RefundRequestRepository;
import com.paylink.payment.domain.RefundRequest;
import com.paylink.payment.infrastructure.persistence.entity.RefundRequestEntity;
import com.paylink.payment.infrastructure.persistence.repository.SpringDataRefundRequestRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class RefundRequestRepositoryAdapter implements RefundRequestRepository {

    private final SpringDataRefundRequestRepository repository;

    public RefundRequestRepositoryAdapter(SpringDataRefundRequestRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RefundRequest> findById(UUID id) {
        return repository.findById(id).map(RefundRequestEntity::toDomain);
    }

    @Override
    public void save(RefundRequest refundRequest) {
        RefundRequestEntity entity = repository.findById(refundRequest.getId()).orElse(null);
        if (entity == null) {
            entity = RefundRequestEntity.fromDomain(refundRequest);
        } else {
            entity.updateFromDomain(refundRequest);
        }
        repository.save(entity);
    }
}