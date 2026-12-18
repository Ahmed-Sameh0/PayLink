package com.paylink.catalog.application.ports;

/** Admin actions on the catalog are audited (FR-25). Implemented by the audit module (D). */
public interface CatalogAuditPort {

    void record(String actorId, String action, String billerCode, String reason);
}
