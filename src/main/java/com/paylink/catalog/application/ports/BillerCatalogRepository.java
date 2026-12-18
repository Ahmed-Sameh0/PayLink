package com.paylink.catalog.application.ports;

import java.util.List;
import java.util.Optional;

import com.paylink.catalog.domain.Biller;

public interface BillerCatalogRepository {

    Optional<Biller> findByCode(String code);

    List<Biller> findAll();

    void save(Biller biller);
}
