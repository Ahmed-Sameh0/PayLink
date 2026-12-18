package com.paylink.fees.infrastructure.persistence.adapter;

import com.paylink.fees.application.ports.FeeRuleRepository;
import com.paylink.fees.domain.FeeRuleDefinition;
import com.paylink.fees.infrastructure.persistence.repository.SpringDataFeeRuleRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class FeeRuleRepositoryAdapter implements FeeRuleRepository {

    private final SpringDataFeeRuleRepository repository;

    public FeeRuleRepositoryAdapter(SpringDataFeeRuleRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<FeeRuleDefinition> findByBillerCode(String billerCode) {
        return repository.findById(billerCode).map(entity -> entity.toDomain());
    }
}
