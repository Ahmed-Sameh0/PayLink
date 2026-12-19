package com.paylink.catalog.infrastructure.persistence.repository;

import com.paylink.catalog.infrastructure.persistence.entity.BillerEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataBillerRepository extends JpaRepository<BillerEntity, String> {

    @EntityGraph(attributePaths = {"services"})
    Optional<BillerEntity> findWithServicesByCode(String code);

    @EntityGraph(attributePaths = {"services"})
    java.util.List<BillerEntity> findAllByOrderByCode();
}
