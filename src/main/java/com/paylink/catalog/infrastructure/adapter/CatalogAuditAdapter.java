package com.paylink.catalog.infrastructure.adapter;

import com.paylink.catalog.application.ports.CatalogAuditPort;
import com.paylink.shared.audit.ActorType;
import com.paylink.shared.audit.AuditLogPort;
import com.paylink.shared.audit.AuditRecord;
import java.time.Clock;
import java.util.Objects;

public class CatalogAuditAdapter implements CatalogAuditPort {

    private final AuditLogPort audit;
    private final Clock clock;

    public CatalogAuditAdapter(AuditLogPort audit, Clock clock) {
        this.audit = Objects.requireNonNull(audit);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void record(String actorId, String action, String billerCode, String reason) {
        audit.record(new AuditRecord(
                actorId,
                actorId == null ? ActorType.SYSTEM : ActorType.USER,
                action,
                "BILLER",
                billerCode,
                reason == null || reason.isBlank() ? action : reason,
                null,
                clock.instant()));
    }
}
