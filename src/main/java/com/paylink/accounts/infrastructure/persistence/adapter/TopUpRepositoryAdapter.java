package com.paylink.accounts.infrastructure.persistence.adapter;

import com.paylink.accounts.application.ports.TopUpRepository;
import com.paylink.accounts.domain.WalletTopUp;
import com.paylink.accounts.infrastructure.persistence.entity.WalletTopUpEntity;
import com.paylink.accounts.infrastructure.persistence.repository.SpringDataTopUpRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class TopUpRepositoryAdapter implements TopUpRepository {

  private final SpringDataTopUpRepository repository;

  public TopUpRepositoryAdapter(SpringDataTopUpRepository repository) {
    this.repository = repository;
  }

  @Override
  public void save(WalletTopUp topUp) {
    repository.save(WalletTopUpEntity.fromDomain(topUp));
  }
}
