package com.paylink.accounts.infrastructure.persistence.repository;

import com.paylink.accounts.domain.BalanceBucket;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.infrastructure.persistence.entity.LedgerEntryEntity;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataLedgerRepository extends JpaRepository<LedgerEntryEntity, Long> {

  /** The balance of a bucket: credits minus debits. Null when there are no entries yet. */
  @Query(
      "select sum(case when e.direction = com.paylink.accounts.domain.EntryDirection.CREDIT "
          + "then e.amount else -e.amount end) "
          + "from LedgerEntryEntity e where e.walletId = :walletId and e.bucket = :bucket")
  BigDecimal balanceOf(@Param("walletId") UUID walletId, @Param("bucket") BalanceBucket bucket);

  boolean existsByWalletIdAndReference(UUID walletId, String reference);

  @Query(
      "select sum(e.amount) from LedgerEntryEntity e "
          + "where e.type = :type and e.paymentReference = :paymentReference")
  BigDecimal sumAmount(
      @Param("type") LedgerEntryType type, @Param("paymentReference") String paymentReference);
}
