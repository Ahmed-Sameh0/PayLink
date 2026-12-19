package com.paylink.accounts.infrastructure.persistence.adapter;

import com.paylink.accounts.application.ports.FundsHoldRepository;
import com.paylink.accounts.domain.FundsHold;
import com.paylink.accounts.infrastructure.persistence.entity.FundsHoldEntity;
import com.paylink.accounts.infrastructure.persistence.repository.SpringDataFundsHoldRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class FundsHoldRepositoryAdapter implements FundsHoldRepository {

  private final SpringDataFundsHoldRepository repository;

  public FundsHoldRepositoryAdapter(SpringDataFundsHoldRepository repository) {
    this.repository = repository;
  }

  @Override
  public void save(FundsHold hold) {
    FundsHoldEntity entity = repository.findById(hold.getId()).orElse(null);
    if (entity == null) {
      repository.save(FundsHoldEntity.fromDomain(hold));
    } else {
      entity.updateFromDomain(hold);
      repository.save(entity);
    }
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<FundsHold> findByPaymentReference(String paymentReference) {
    return repository.findByPaymentReference(paymentReference).map(FundsHoldEntity::toDomain);
  }
}
