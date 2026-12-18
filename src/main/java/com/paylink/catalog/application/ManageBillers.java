package com.paylink.catalog.application;

import java.util.Objects;

import com.paylink.catalog.application.ports.BillerCatalogRepository;
import com.paylink.catalog.application.ports.CatalogAuditPort;
import com.paylink.catalog.domain.Biller;
import com.paylink.catalog.domain.BillerService;

/** FR-6: an admin adds, edits and disables billers and services. Every action is audited. */
public class ManageBillers {

    private final BillerCatalogRepository repository;
    private final CatalogAuditPort audit;

    public ManageBillers(BillerCatalogRepository repository, CatalogAuditPort audit) {
        this.repository = Objects.requireNonNull(repository);
        this.audit = Objects.requireNonNull(audit);
    }

    public Biller register(String actorId, String code, String name, String reason) {
        if (repository.findByCode(code).isPresent()) {
            throw new IllegalArgumentException("Biller already exists: " + code);
        }
        Biller biller = new Biller(code, name);
        repository.save(biller);
        audit.record(actorId, "BILLER_REGISTERED", code, reason);
        return biller;
    }

    public void addService(String actorId, String billerCode, BillerService service, String reason) {
        Biller biller = load(billerCode);
        biller.addService(service);
        repository.save(biller);
        audit.record(actorId, "SERVICE_ADDED:" + service.getServiceType(), billerCode, reason);
    }

    public void rename(String actorId, String billerCode, String newName, String reason) {
        Biller biller = load(billerCode);
        biller.rename(newName);
        repository.save(biller);
        audit.record(actorId, "BILLER_RENAMED", billerCode, reason);
    }

    public void disable(String actorId, String billerCode, String reason) {
        Biller biller = load(billerCode);
        biller.disable();
        repository.save(biller);
        audit.record(actorId, "BILLER_DISABLED", billerCode, reason);
    }

    public void enable(String actorId, String billerCode, String reason) {
        Biller biller = load(billerCode);
        biller.enable();
        repository.save(biller);
        audit.record(actorId, "BILLER_ENABLED", billerCode, reason);
    }

    public void disableService(String actorId, String billerCode, String serviceType, String reason) {
        Biller biller = load(billerCode);
        BillerService service = biller.findService(serviceType)
                .orElseThrow(() -> new BillerNotFoundException(billerCode + "/" + serviceType));
        service.disable();
        repository.save(biller);
        audit.record(actorId, "SERVICE_DISABLED:" + serviceType, billerCode, reason);
    }

    private Biller load(String code) {
        return repository.findByCode(code).orElseThrow(() -> new BillerNotFoundException(code));
    }
}
