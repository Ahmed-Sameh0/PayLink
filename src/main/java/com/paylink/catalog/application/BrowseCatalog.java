package com.paylink.catalog.application;

import java.util.List;
import java.util.Objects;

import com.paylink.catalog.application.ports.BillerCatalogRepository;
import com.paylink.catalog.domain.Biller;

/** FR-7: customers see active billers and the input fields each service requires. */
public class BrowseCatalog {

    private final BillerCatalogRepository repository;

    public BrowseCatalog(BillerCatalogRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public List<Biller> listActiveBillers() {
        return repository.findAll().stream().filter(Biller::isEnabled).toList();
    }
}
