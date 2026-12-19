package com.paylink.accounts.infrastructure.persistence.repository;

import com.paylink.accounts.infrastructure.persistence.entity.AccountEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataAccountRepository extends JpaRepository<AccountEntity, UUID> {

  Optional<AccountEntity> findByPhone(String phone);
}
