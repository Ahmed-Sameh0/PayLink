package com.paylink.fees.infrastructure.persistence.repository;

import com.paylink.fees.infrastructure.persistence.entity.PromotionEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataPromotionRepository extends JpaRepository<PromotionEntity, Long> {

    List<PromotionEntity> findByBillerCodeAndEnabledTrue(String billerCode);
}
