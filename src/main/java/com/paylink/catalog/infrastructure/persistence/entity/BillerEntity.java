package com.paylink.catalog.infrastructure.persistence.entity;

import com.paylink.catalog.domain.Biller;
import com.paylink.catalog.domain.BillerService;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "billers")
public class BillerEntity {

    @Id
    @Column(name = "biller_code", length = 50)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private boolean enabled;

    @OneToMany(mappedBy = "biller", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.LAZY)
    private List<BillerServiceEntity> services = new ArrayList<>();

    protected BillerEntity() {}

    public static BillerEntity fromDomain(Biller biller) {
        BillerEntity entity = new BillerEntity();
        entity.code = biller.getCode();
        entity.updateFromDomain(biller);
        return entity;
    }

    public void updateFromDomain(Biller biller) {
        code = biller.getCode();
        name = biller.getName();
        enabled = biller.isEnabled();
        Map<String, BillerServiceEntity> existing = new HashMap<>();
        services.forEach(service -> existing.put(service.getServiceType(), service));
        List<BillerServiceEntity> updated = new ArrayList<>();
        for (BillerService service : biller.getServices()) {
            BillerServiceEntity entity = existing.get(service.getServiceType());
            if (entity == null) {
                entity = new BillerServiceEntity();
                entity.setBiller(this);
            }
            entity.updateFromDomain(service);
            updated.add(entity);
        }
        services.removeIf(service -> !updated.contains(service));
        updated.stream().filter(service -> !services.contains(service)).forEach(services::add);
    }

    public Biller toDomain() {
        Biller biller = new Biller(code, name);
        if (!enabled) {
            biller.disable();
        }
        services.forEach(service -> biller.addService(service.toDomain()));
        return biller;
    }
}
