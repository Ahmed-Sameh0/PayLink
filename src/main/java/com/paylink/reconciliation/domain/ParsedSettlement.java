package com.paylink.reconciliation.domain;

import java.util.List;

public record ParsedSettlement(List<SettlementRecord> records, List<String> unreadableLines) {
}
