package com.paylink.reconciliation.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ReconciliationReport(
        UUID id,
        String billerCode,
        LocalDate settlementDate,
        Instant createdAt,
        int totalRecords,
        int matchedCount,
        List<ReconciliationDifference> differences,
        List<UnknownResolution> resolvedUnknowns,
        List<String> unreadableLines) {

    public boolean hasDifferences() {
        return !differences.isEmpty();
    }
}
