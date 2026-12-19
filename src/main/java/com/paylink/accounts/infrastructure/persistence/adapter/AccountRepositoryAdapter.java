package com.paylink.accounts.infrastructure.persistence.adapter;

import com.paylink.accounts.application.exception.PhoneAlreadyRegisteredException;
import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.infrastructure.persistence.entity.AccountEntity;
import com.paylink.accounts.infrastructure.persistence.repository.SpringDataAccountRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class AccountRepositoryAdapter implements AccountRepository {

  private final SpringDataAccountRepository repository;

  public AccountRepositoryAdapter(SpringDataAccountRepository repository) {
    this.repository = repository;
  }

  @Override
  public void save(AccountHolder account) {
    AccountEntity entity = repository.findById(account.getId()).orElse(null);
    if (entity == null) {
      entity = AccountEntity.fromDomain(account);
    } else {
      entity.updateFromDomain(account);
    }
    try {
      repository.saveAndFlush(entity);
    } catch (DataIntegrityViolationException e) {
      // Two registrations with the same phone raced; the unique constraint decided.
      throw new PhoneAlreadyRegisteredException("Phone number already registered");
    }
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<AccountHolder> findById(UUID id) {
    return repository.findById(id).map(AccountEntity::toDomain);
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<AccountHolder> findByPhone(String normalisedPhone) {
    return repository.findByPhone(normalisedPhone).map(AccountEntity::toDomain);
  }
}
