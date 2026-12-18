package com.paylink.catalog.infrastructure.persistence.entity;

import com.paylink.catalog.domain.FieldType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "required_input_fields")
public class RequiredInputFieldEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private BillerServiceEntity service;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(name = "data_type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private FieldType dataType;

    @Column(nullable = false)
    private boolean required;

    protected RequiredInputFieldEntity() {}

    void setService(BillerServiceEntity value) {
        service = value;
    }

    void setName(String value) {
        name = value;
    }

    void setDataType(FieldType value) {
        dataType = value;
    }

    void setRequired(boolean value) {
        required = value;
    }

    String getName() {
        return name;
    }

    FieldType getDataType() {
        return dataType;
    }

    boolean isRequired() {
        return required;
    }
}
