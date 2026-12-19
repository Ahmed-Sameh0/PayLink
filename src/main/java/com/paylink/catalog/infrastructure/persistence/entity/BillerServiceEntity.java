package com.paylink.catalog.infrastructure.persistence.entity;

import com.paylink.catalog.domain.BillerService;
import com.paylink.catalog.domain.FieldType;
import com.paylink.catalog.domain.RequiredInputField;
import com.paylink.shared.domain.Money;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "biller_services")
public class BillerServiceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biller_code", nullable = false)
    private BillerEntity biller;

    @Column(name = "service_type", nullable = false, length = 60)
    private String serviceType;

    @Column(name = "minimum_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal minimumAmount;

    @Column(name = "maximum_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal maximumAmount;

    @Column(nullable = false, length = 10)
    private String currency;

    @Column(nullable = false)
    private boolean enabled;

    @OneToMany(mappedBy = "service", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.LAZY)
    private List<RequiredInputFieldEntity> requiredFields = new ArrayList<>();

    protected BillerServiceEntity() {}

    void setBiller(BillerEntity value) {
        biller = value;
    }

    String getServiceType() {
        return serviceType;
    }

    void updateFromDomain(BillerService service) {
        serviceType = service.getServiceType();
        minimumAmount = service.getMinimumAmount().getAmount();
        maximumAmount = service.getMaximumAmount().getAmount();
        currency = service.getMinimumAmount().getCurrency();
        enabled = service.isEnabled();
        requiredFields.clear();
        service.getRequiredFields().forEach(field -> {
            RequiredInputFieldEntity entity = new RequiredInputFieldEntity();
            entity.setService(this);
            entity.setName(field.name());
            entity.setDataType(field.dataType());
            entity.setRequired(field.required());
            requiredFields.add(entity);
        });
    }

    BillerService toDomain() {
        List<RequiredInputField> fields = requiredFields.stream()
                .map(field -> new RequiredInputField(
                        field.getName(), field.getDataType(), field.isRequired()))
                .toList();
        BillerService service = new BillerService(
                serviceType,
                new Money(minimumAmount, currency),
                new Money(maximumAmount, currency),
                fields);
        if (!enabled) {
            service.disable();
        }
        return service;
    }
}
