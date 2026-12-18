package com.paylink.catalog.config;

import com.paylink.catalog.application.BrowseCatalog;
import com.paylink.catalog.application.ManageBillers;
import com.paylink.catalog.application.ResolveBillerService;
import com.paylink.catalog.application.ports.BillerCatalogRepository;
import com.paylink.catalog.application.ports.CatalogAuditPort;
import com.paylink.catalog.infrastructure.adapter.CatalogAuditAdapter;
import com.paylink.shared.audit.AuditLogPort;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CatalogConfig {

    @Bean
    BrowseCatalog browseCatalog(BillerCatalogRepository repository) {
        return new BrowseCatalog(repository);
    }

    @Bean
    ResolveBillerService resolveBillerService(BillerCatalogRepository repository) {
        return new ResolveBillerService(repository);
    }

    @Bean
    CatalogAuditPort catalogAuditPort(AuditLogPort audit, Clock clock) {
        return new CatalogAuditAdapter(audit, clock);
    }

    @Bean
    ManageBillers manageBillers(
            BillerCatalogRepository repository, CatalogAuditPort audit) {
        return new ManageBillers(repository, audit);
    }
}
