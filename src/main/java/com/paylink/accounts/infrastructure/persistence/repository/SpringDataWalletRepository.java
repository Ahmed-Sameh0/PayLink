package com.paylink.accounts.infrastructure.persistence.repository;

import com.paylink.accounts.infrastructure.persistence.entity.WalletEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataWalletRepository extends JpaRepository<WalletEntity, UUID> {

  Optional<WalletEntity> findByOwnerId(UUID ownerId);

  /** SELECT ... WITH (UPDLOCK, ROWLOCK): other transactions wait here until this one ends. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select w from WalletEntity w where w.ownerId = :ownerId")
  Optional<WalletEntity> findByOwnerIdForUpdate(@Param("ownerId") UUID ownerId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select w from WalletEntity w where w.id = :id")
  Optional<WalletEntity> findByIdForUpdate(@Param("id") UUID id);
}
