package com.paylink.reconciliation.application.ports;

import com.paylink.reconciliation.domain.ReconciliationReport;

public interface ReconciliationReportRepository {

    void save(ReconciliationReport report);
}
