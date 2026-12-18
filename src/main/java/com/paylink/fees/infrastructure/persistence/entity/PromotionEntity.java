package com.paylink.fees.infrastructure.persistence.entity;

import com.paylink.fees.domain.Promotion;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "promotions")
public class PromotionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "biller_code", nullable = false, length = 50)
    private String billerCode;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(nullable = false)
    private boolean enabled;

    protected PromotionEntity() {}

    public Promotion toDomain() {
        return new Promotion(billerCode, startsAt, endsAt, enabled);
    }
}
