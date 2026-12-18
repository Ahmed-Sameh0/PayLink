package com.paylink.fees.infrastructure.persistence.adapter;

import com.paylink.fees.application.ports.PromotionRepository;
import com.paylink.fees.domain.Promotion;
import com.paylink.fees.infrastructure.persistence.repository.SpringDataPromotionRepository;
import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class PromotionRepositoryAdapter implements PromotionRepository {

    private final SpringDataPromotionRepository repository;

    public PromotionRepositoryAdapter(SpringDataPromotionRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Promotion> findByBillerCode(String billerCode) {
        return repository.findByBillerCodeAndEnabledTrue(billerCode)
                .stream().map(entity -> entity.toDomain()).toList();
    }
}
