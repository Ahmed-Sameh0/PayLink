package com.paylink.reconciliation.application;

import java.io.Reader;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.paylink.payment.domain.PaymentStatus;
import com.paylink.reconciliation.application.ports.PaymentLookupPort;
import com.paylink.reconciliation.application.ports.PaymentLookupPort.PaymentSnapshot;
import com.paylink.reconciliation.application.ports.ReconciliationReportRepository;
import com.paylink.reconciliation.application.ports.UnknownPaymentResolverPort;
import com.paylink.reconciliation.domain.DifferenceType;
import com.paylink.reconciliation.domain.ParsedSettlement;
import com.paylink.reconciliation.domain.ReconciliationDifference;
import com.paylink.reconciliation.domain.ReconciliationReport;
import com.paylink.reconciliation.domain.SettlementFileParser;
import com.paylink.reconciliation.domain.SettlementRecord;
import com.paylink.reconciliation.domain.SettlementResult;
import com.paylink.reconciliation.domain.UnknownResolution;

/**
 * Nightly reconciliation of one biller (FR-26).
 *
 * <p>Differences are only reported for support review; this class has no wallet port, so it
 * cannot debit or credit a wallet (decision D-2). The one automatic action is for payments in
 * UNKNOWN, which the brief says reconciliation settles.
 */
public class ReconcileSettlement {

    private final PaymentLookupPort payments;
    private final UnknownPaymentResolverPort resolver;
    private final ReconciliationReportRepository reports;
    private final Clock clock;

    public ReconcileSettlement(PaymentLookupPort payments, UnknownPaymentResolverPort resolver,
            ReconciliationReportRepository reports, Clock clock) {
        this.payments = Objects.requireNonNull(payments);
        this.resolver = Objects.requireNonNull(resolver);
        this.reports = Objects.requireNonNull(reports);
        this.clock = Objects.requireNonNull(clock);
    }

    public ReconciliationReport execute(String billerCode, LocalDate settlementDate, Reader file) {
        ParsedSettlement parsed = SettlementFileParser.parse(file);

        List<ReconciliationDifference> differences = new ArrayList<>();
        List<UnknownResolution> resolutions = new ArrayList<>();
        int matched = 0;

        Map<String, PaymentSnapshot> ours = new HashMap<>();
        payments.findByBillerAndDate(billerCode, settlementDate)
                .forEach(p -> ours.put(p.reference(), p));

        Set<String> seen = new HashSet<>();
        Set<String> duplicates = new HashSet<>();
        for (SettlementRecord record : parsed.records()) {
            String reference = record.paymentReference();
            if (!seen.add(reference)) {
                if (duplicates.add(reference)) {
                    differences.add(new ReconciliationDifference(DifferenceType.DUPLICATE_IN_SETTLEMENT,
                            reference, "Reference appears more than once; only the first line was used"));
                }
                continue;
            }
            PaymentSnapshot payment = ours.get(reference);
            if (payment == null) {
                differences.add(new ReconciliationDifference(DifferenceType.MISSING_IN_PAYLINK,
                        reference, "Biller lists a payment PayLink does not have"));
                continue;
            }
            if (payment.billAmount().getAmount().compareTo(record.amount().getAmount()) != 0) {
                differences.add(new ReconciliationDifference(DifferenceType.AMOUNT_MISMATCH, reference,
                        "PayLink " + payment.billAmount().getAmount() + " vs biller "
                                + record.amount().getAmount()));
                continue;
            }
            if (compareStatus(payment, record, differences, resolutions)) {
                matched++;
            }
        }

        // Payments PayLink has but the file does not list.
        for (PaymentSnapshot payment : ours.values()) {
            if (seen.contains(payment.reference())) {
                continue;
            }
            if (payment.status() == PaymentStatus.COMPLETED) {
                differences.add(new ReconciliationDifference(DifferenceType.MISSING_IN_SETTLEMENT,
                        payment.reference(), "PayLink completed it but the biller did not list it"));
            } else if (payment.status() == PaymentStatus.UNKNOWN) {
                resolver.markFailed(payment.reference(), "Reconciliation: biller has no such payment");
                resolutions.add(new UnknownResolution(payment.reference(), SettlementResult.FAILED));
            }
        }

        ReconciliationReport report = new ReconciliationReport(UUID.randomUUID(), billerCode,
                settlementDate, clock.instant(), parsed.records().size(), matched,
                List.copyOf(differences), List.copyOf(resolutions), parsed.unreadableLines());
        reports.save(report);
        return report;
    }

    /** Returns true when the record matches PayLink's state. */
    private boolean compareStatus(PaymentSnapshot payment, SettlementRecord record,
            List<ReconciliationDifference> differences, List<UnknownResolution> resolutions) {
        PaymentStatus status = payment.status();
        boolean billerPaid = record.result() == SettlementResult.PAID;

        if (status == PaymentStatus.UNKNOWN) {
            if (billerPaid) {
                resolver.confirmCompleted(payment.reference(), "Reconciliation: biller confirms payment");
            } else {
                resolver.markFailed(payment.reference(), "Reconciliation: biller refused payment");
            }
            resolutions.add(new UnknownResolution(payment.reference(), record.result()));
            return false;
        }

        boolean paylinkPaid = status == PaymentStatus.COMPLETED;
        boolean paylinkNotPaid = status == PaymentStatus.FAILED
                || status == PaymentStatus.REFUNDED
                || status == PaymentStatus.REJECTED;

        if ((billerPaid && paylinkPaid) || (!billerPaid && paylinkNotPaid)) {
            return true;
        }
        differences.add(new ReconciliationDifference(DifferenceType.STATUS_MISMATCH,
                payment.reference(), "Biller says " + record.result() + ", PayLink has " + status));
        return false;
    }
}
