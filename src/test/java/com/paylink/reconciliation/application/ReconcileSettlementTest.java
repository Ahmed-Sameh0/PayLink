package com.paylink.reconciliation.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.paylink.payment.domain.PaymentStatus;
import com.paylink.reconciliation.application.ports.PaymentLookupPort.PaymentSnapshot;
import com.paylink.reconciliation.application.ports.ReconciliationReportRepository;
import com.paylink.reconciliation.application.ports.UnknownPaymentResolverPort;
import com.paylink.reconciliation.domain.DifferenceType;
import com.paylink.reconciliation.domain.ReconciliationReport;
import com.paylink.reconciliation.domain.SettlementResult;
import com.paylink.shared.domain.Money;

class ReconcileSettlementTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 17);

    private final List<PaymentSnapshot> paylinkPayments = new ArrayList<>();
    private final List<String> resolverCalls = new ArrayList<>();
    private final List<ReconciliationReport> savedReports = new ArrayList<>();
    private ReconcileSettlement reconcile;

    private static Money egp(String value) {
        return new Money(new BigDecimal(value), "EGP");
    }

    private void paylinkHas(String reference, String amount, PaymentStatus status) {
        paylinkPayments.add(new PaymentSnapshot(reference, egp(amount), status));
    }

    @BeforeEach
    void setUp() {
        UnknownPaymentResolverPort resolver = new UnknownPaymentResolverPort() {
            @Override
            public void confirmCompleted(String paymentReference, String reason) {
                resolverCalls.add("COMPLETE:" + paymentReference);
            }

            @Override
            public void markFailed(String paymentReference, String reason) {
                resolverCalls.add("FAIL:" + paymentReference);
            }
        };
        ReconciliationReportRepository repository = savedReports::add;
        Clock clock = Clock.fixed(Instant.parse("2026-12-18T01:00:00Z"), ZoneOffset.UTC);
        reconcile = new ReconcileSettlement((biller, date) -> paylinkPayments, resolver, repository, clock);
    }

    private ReconciliationReport run(String csv) {
        return reconcile.execute("ELECTROCO", DATE, new StringReader("reference,amount,status\n" + csv));
    }

    @Test
    void matchingFileGivesAnEmptyDifferenceList() {
        paylinkHas("P1", "350.00", PaymentStatus.COMPLETED);
        paylinkHas("P2", "90.00", PaymentStatus.FAILED);

        ReconciliationReport report = run("P1,350.00,PAID\nP2,90.00,FAILED");

        assertFalse(report.hasDifferences());
        assertEquals(2, report.matchedCount());
        assertEquals(2, report.totalRecords());
        assertEquals(1, savedReports.size());
    }

    /** Hard case 7. */
    @Test
    void billerPaidButPayLinkHasFailedIsFlaggedForSupport() {
        paylinkHas("P1", "350.00", PaymentStatus.FAILED);

        ReconciliationReport report = run("P1,350.00,PAID");

        assertEquals(1, report.differences().size());
        assertEquals(DifferenceType.STATUS_MISMATCH, report.differences().get(0).type());
        assertEquals("P1", report.differences().get(0).paymentReference());
        // flagged only: nothing was changed on the payment
        assertTrue(resolverCalls.isEmpty());
    }

    @Test
    void amountMismatchIsFlagged() {
        paylinkHas("P1", "350.00", PaymentStatus.COMPLETED);
        ReconciliationReport report = run("P1,340.00,PAID");
        assertEquals(DifferenceType.AMOUNT_MISMATCH, report.differences().get(0).type());
    }

    @Test
    void settlementListsAPaymentPayLinkDoesNotHave() {
        ReconciliationReport report = run("GHOST,10.00,PAID");
        assertEquals(DifferenceType.MISSING_IN_PAYLINK, report.differences().get(0).type());
    }

    @Test
    void completedPaymentMissingFromTheFileIsFlagged() {
        paylinkHas("P1", "350.00", PaymentStatus.COMPLETED);
        ReconciliationReport report = run("");
        assertEquals(DifferenceType.MISSING_IN_SETTLEMENT, report.differences().get(0).type());
    }

    @Test
    void failedPaymentMissingFromTheFileIsNotADifference() {
        paylinkHas("P1", "350.00", PaymentStatus.FAILED);
        paylinkHas("P2", "350.00", PaymentStatus.REJECTED);
        assertFalse(run("").hasDifferences());
    }

    @Test
    void unknownPaymentConfirmedByTheBillerBecomesCompleted() {
        paylinkHas("P1", "350.00", PaymentStatus.UNKNOWN);

        ReconciliationReport report = run("P1,350.00,PAID");

        assertEquals(List.of("COMPLETE:P1"), resolverCalls);
        assertEquals(SettlementResult.PAID, report.resolvedUnknowns().get(0).outcome());
        assertFalse(report.hasDifferences());
    }

    @Test
    void unknownPaymentRefusedByTheBillerBecomesFailed() {
        paylinkHas("P1", "350.00", PaymentStatus.UNKNOWN);
        run("P1,350.00,FAILED");
        assertEquals(List.of("FAIL:P1"), resolverCalls);
    }

    @Test
    void unknownPaymentNotInTheFileBecomesFailed() {
        paylinkHas("P1", "350.00", PaymentStatus.UNKNOWN);
        ReconciliationReport report = run("");
        assertEquals(List.of("FAIL:P1"), resolverCalls);
        assertEquals(1, report.resolvedUnknowns().size());
    }

    @Test
    void unknownPaymentWithAWrongAmountIsNotResolvedAutomatically() {
        paylinkHas("P1", "350.00", PaymentStatus.UNKNOWN);
        ReconciliationReport report = run("P1,10.00,PAID");
        assertTrue(resolverCalls.isEmpty());
        assertEquals(DifferenceType.AMOUNT_MISMATCH, report.differences().get(0).type());
    }

    @Test
    void duplicateReferenceInTheFileIsFlaggedOnceAndCountedOnce() {
        paylinkHas("P1", "350.00", PaymentStatus.COMPLETED);
        ReconciliationReport report = run("P1,350.00,PAID\nP1,350.00,PAID\nP1,350.00,PAID");
        assertEquals(1, report.differences().size());
        assertEquals(DifferenceType.DUPLICATE_IN_SETTLEMENT, report.differences().get(0).type());
        assertEquals(1, report.matchedCount());
    }

    @Test
    void unreadableLinesAreReportedAndTheRestIsProcessed() {
        paylinkHas("P1", "350.00", PaymentStatus.COMPLETED);
        ReconciliationReport report = run("P1,350.00,PAID\ngarbage line");
        assertEquals(1, report.matchedCount());
        assertEquals(1, report.unreadableLines().size());
    }

    @Test
    void completedInPayLinkButBillerSaysFailedIsFlagged() {
        paylinkHas("P1", "350.00", PaymentStatus.COMPLETED);
        assertEquals(DifferenceType.STATUS_MISMATCH, run("P1,350.00,FAILED").differences().get(0).type());
    }
}
