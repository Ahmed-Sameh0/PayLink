package com.paylink.fees.infrastructure.persistence.repository;

import com.paylink.fees.infrastructure.persistence.entity.FeeRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataFeeRuleRepository extends JpaRepository<FeeRuleEntity, String> {}
