package com.paylink.accounts.infrastructure.persistence.repository;

import com.paylink.accounts.infrastructure.persistence.entity.FundsHoldEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataFundsHoldRepository extends JpaRepository<FundsHoldEntity, UUID> {

  Optional<FundsHoldEntity> findByPaymentReference(String paymentReference);
}
