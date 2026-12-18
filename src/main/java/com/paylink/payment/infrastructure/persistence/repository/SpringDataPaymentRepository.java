package com.paylink.payment.infrastructure.persistence.repository;

import com.paylink.payment.domain.PaymentStatus;
import com.paylink.payment.infrastructure.persistence.entity.PaymentEntity;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataPaymentRepository
        extends JpaRepository<PaymentEntity, String> {

    Optional<PaymentEntity> findByIdempotencyKey(String idempotencyKey);

    List<PaymentEntity> findByBillerCodeAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            String billerCode,
            Instant startInclusive,
            Instant endExclusive
    );

    long countByCustomerIdAndCreatedAtGreaterThanEqual(
            String customerId,
            Instant since
    );

    @Query("""
            SELECT COALESCE(SUM(p.totalAmount), 0)
            FROM PaymentEntity p
            WHERE p.customerId = :customerId
              AND p.createdAt >= :since
              AND p.status IN :statuses
            """)
    BigDecimal sumBillAmountByCustomerIdAndCreatedAtSince(
            @Param("customerId") String customerId,
            @Param("since") Instant since,
            @Param("statuses") Collection<PaymentStatus> statuses
    );
}