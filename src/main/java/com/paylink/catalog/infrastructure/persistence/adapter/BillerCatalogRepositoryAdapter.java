package com.paylink.catalog.infrastructure.persistence.adapter;

import com.paylink.catalog.application.ports.BillerCatalogRepository;
import com.paylink.catalog.domain.Biller;
import com.paylink.catalog.infrastructure.persistence.entity.BillerEntity;
import com.paylink.catalog.infrastructure.persistence.repository.SpringDataBillerRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class BillerCatalogRepositoryAdapter implements BillerCatalogRepository {

    private final SpringDataBillerRepository repository;

    public BillerCatalogRepositoryAdapter(SpringDataBillerRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Biller> findByCode(String code) {
        return repository.findWithServicesByCode(code).map(BillerEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Biller> findAll() {
        return repository.findAllByOrderByCode().stream().map(BillerEntity::toDomain).toList();
    }

    @Override
    public void save(Biller biller) {
        BillerEntity entity = repository.findWithServicesByCode(biller.getCode())
                .orElseGet(() -> BillerEntity.fromDomain(biller));
        entity.updateFromDomain(biller);
        repository.save(entity);
    }
}
