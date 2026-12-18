package com.paylink.fees.infrastructure.persistence.entity;

import com.paylink.fees.domain.FeeRuleDefinition;
import com.paylink.fees.domain.FeeRuleType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "fee_rules")
public class FeeRuleEntity {

    @Id
    @Column(name = "biller_code", length = 50)
    private String billerCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FeeRuleType type;

    @Column(name = "fixed_amount", precision = 19, scale = 4)
    private BigDecimal fixedAmount;

    @Column(precision = 9, scale = 6)
    private BigDecimal percentage;

    @Column(name = "minimum_fee", precision = 19, scale = 4)
    private BigDecimal minimumFee;

    @Column(precision = 19, scale = 4)
    private BigDecimal threshold;

    @Column(name = "fee_at_or_below_threshold", precision = 19, scale = 4)
    private BigDecimal feeAtOrBelowThreshold;

    @Column(name = "fee_above_threshold", precision = 19, scale = 4)
    private BigDecimal feeAboveThreshold;

    @Column(name = "commission_rate", nullable = false, precision = 9, scale = 6)
    private BigDecimal commissionRate;

    protected FeeRuleEntity() {}

    public FeeRuleDefinition toDomain() {
        return new FeeRuleDefinition(
                billerCode,
                type,
                fixedAmount,
                percentage,
                minimumFee,
                threshold,
                feeAtOrBelowThreshold,
                feeAboveThreshold);
    }
}
