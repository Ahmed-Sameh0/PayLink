package com.paylink.accounts.infrastructure.persistence.adapter;

import com.paylink.accounts.application.ports.LedgerRepository;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.infrastructure.persistence.entity.LedgerEntryEntity;
import com.paylink.accounts.infrastructure.persistence.repository.SpringDataLedgerRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class LedgerRepositoryAdapter implements LedgerRepository {

  private final SpringDataLedgerRepository repository;

  @PersistenceContext private EntityManager entityManager;

  public LedgerRepositoryAdapter(SpringDataLedgerRepository repository) {
    this.repository = repository;
  }

  @Override
  public List<LedgerEntry> findHistory(UUID walletId, int limit, int offset) {
    return entityManager
        .createQuery(
            "select e from LedgerEntryEntity e where e.walletId = :walletId order by e.seq desc",
            LedgerEntryEntity.class)
        .setParameter("walletId", walletId)
        .setFirstResult(offset)
        .setMaxResults(limit)
        .getResultList()
        .stream()
        .map(LedgerEntryEntity::toDomain)
        .toList();
  }

  @Override
  public boolean existsByWalletIdAndReference(UUID walletId, String reference) {
    return repository.existsByWalletIdAndReference(walletId, reference);
  }

  @Override
  public BigDecimal sumAmountByTypeAndPaymentReference(LedgerEntryType type, String paymentReference) {
    BigDecimal sum = repository.sumAmount(type, paymentReference);
    return sum == null ? BigDecimal.ZERO : sum;
  }
}
