package com.paylink.catalog.application;

import java.util.Map;
import java.util.Objects;

import com.paylink.catalog.application.ports.BillerCatalogRepository;
import com.paylink.catalog.domain.Biller;
import com.paylink.catalog.domain.BillerService;
import com.paylink.catalog.domain.InvalidBillerRequestException;
import com.paylink.shared.domain.Money;

/**
 * Public interface of the Catalog for Payment Processing. Before any money is held, Payment calls
 * this to confirm the biller and service are active, the inputs are complete and the amount fits.
 */
public class ResolveBillerService {

    private final BillerCatalogRepository repository;

    public ResolveBillerService(BillerCatalogRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public BillerService execute(String billerCode, String serviceType,
            Map<String, String> inputs, Money amount) {
        Biller biller = repository.findByCode(billerCode)
                .orElseThrow(() -> new BillerNotFoundException(billerCode));

        if (!biller.isEnabled()) {
            throw new InvalidBillerRequestException("BILLER_DISABLED",
                    "Biller is currently unavailable: " + billerCode);
        }
        BillerService service = biller.findService(serviceType)
                .orElseThrow(() -> new BillerNotFoundException(billerCode + "/" + serviceType));
        if (!service.isEnabled()) {
            throw new InvalidBillerRequestException("SERVICE_DISABLED",
                    "Service is currently unavailable: " + serviceType);
        }
        service.validateRequest(inputs, amount);
        return service;
    }
}
