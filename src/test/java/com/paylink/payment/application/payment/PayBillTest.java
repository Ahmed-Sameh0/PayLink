package com.paylink.payment.application.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.catalog.application.ResolveBillerService;
import com.paylink.catalog.application.ports.BillerCatalogRepository;
import com.paylink.catalog.domain.Biller;
import com.paylink.catalog.domain.BillerService;
import com.paylink.catalog.domain.FieldType;
import com.paylink.catalog.domain.RequiredInputField;
import com.paylink.fees.application.CalculateFee;
import com.paylink.fees.application.ports.FeeRuleRepository;
import com.paylink.fees.application.ports.PromotionRepository;
import com.paylink.fees.domain.FeeRuleDefinition;
import com.paylink.fraud.application.CheckFraud;
import com.paylink.fraud.application.ports.AccountBlockPort;
import com.paylink.fraud.application.ports.AccountVerificationPort;
import com.paylink.fraud.application.ports.PaymentActivityPort;
import com.paylink.fraud.domain.FraudLimits;
import com.paylink.payment.application.ports.BillerGatewayPort;
import com.paylink.payment.application.ports.PaymentRepository;
import com.paylink.payment.application.ports.WalletPort;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.shared.domain.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PayBillTest {

    private static final String CUSTOMER_ID = "a18d7d0a-5e88-4ee0-a921-827d32e7bd35";

    @Test
    void calculatesFeeHoldsFundsAndCompletesOnlyOnceForAnIdempotentRequest() {
        TestContext context = new TestContext(BillerSubmissionResult.Outcome.CONFIRMED);

        Payment first = context.payBill.execute(
                "PAY-1",
                "IDEM-1",
                CUSTOMER_ID,
                "ELECTROCO",
                "ELECTRICITY",
                "12345678",
                money("350.00"),
                Map.of("meterNumber", "12345678"));
        Payment replay = context.payBill.execute(
                "PAY-1",
                "IDEM-1",
                CUSTOMER_ID,
                "ELECTROCO",
                "ELECTRICITY",
                "12345678",
                money("350.00"),
                Map.of("meterNumber", "12345678"));

        assertEquals(PaymentStatus.COMPLETED, first.getStatus());
        assertEquals(money("2.50"), first.getFeeAmount());
        assertEquals(money("352.50"), first.getTotalAmount());
        assertEquals(PaymentStatus.COMPLETED, replay.getStatus());
        assertEquals(1, context.gateway.submitCount);
        assertEquals(1, context.wallet.holdCount);
        assertEquals(1, context.wallet.captureCount);
    }

    @Test
    void billerRefusalReleasesTheWalletHold() {
        TestContext context = new TestContext(BillerSubmissionResult.Outcome.REFUSED);

        Payment payment = context.payBill.execute(
                "PAY-2",
                "IDEM-2",
                CUSTOMER_ID,
                "ELECTROCO",
                "ELECTRICITY",
                "12345678",
                money("350.00"),
                Map.of("meterNumber", "12345678"));

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals(1, context.wallet.releaseCount);
        assertTrue(payment.getHistories().stream()
                .anyMatch(history -> history.getToStatus() == PaymentStatus.FAILED));
    }

    private static Money money(String amount) {
        return new Money(new BigDecimal(amount), "EGP");
    }

    private static final class TestContext {
        private final InMemoryPayments payments = new InMemoryPayments();
        private final TestWallet wallet = new TestWallet();
        private final TestGateway gateway;
        private final PayBill payBill;

        private TestContext(BillerSubmissionResult.Outcome outcome) {
            gateway = new TestGateway(outcome);
            BillerCatalogRepository catalog = new BillerCatalogRepository() {
                private final Biller biller = createBiller();

                @Override
                public Optional<Biller> findByCode(String code) {
                    return "ELECTROCO".equals(code) ? Optional.of(biller) : Optional.empty();
                }

                @Override
                public List<Biller> findAll() {
                    return List.of(biller);
                }

                @Override
                public void save(Biller value) {
                    throw new UnsupportedOperationException();
                }
            };
            CalculateFee fee = new CalculateFee(
                    (FeeRuleRepository) code -> Optional.of(FeeRuleDefinition.fixed(code, "2.50")),
                    (PromotionRepository) code -> List.of(),
                    Clock.fixed(Instant.parse("2026-12-18T18:00:00Z"), ZoneOffset.UTC));
            PaymentActivityPort activity = new PaymentActivityPort() {
                @Override
                public Money totalPaidSince(String accountId, Instant since) {
                    return Money.zero("EGP");
                }

                @Override
                public long countStartedSince(String accountId, Instant since) {
                    return 0;
                }
            };
            AccountBlockPort blocks = new AccountBlockPort() {
                @Override
                public boolean isBlocked(String accountId, Instant now) {
                    return false;
                }

                @Override
                public void blockUntil(String accountId, String source, Instant until, String reason) {
                    throw new UnsupportedOperationException();
                }
            };
            AccountVerificationPort verification =
                    accountId -> com.paylink.shared.domain.VerificationLevel.BASIC;
            Clock clock = Clock.fixed(Instant.parse("2026-12-18T18:00:00Z"), ZoneOffset.UTC);
            var initiate = new InitiatePayment(payments);
            var refund = new RefundFailedPayment(payments, wallet);
            payBill = new PayBill(
                    initiate,
                    payments,
                    wallet,
                    gateway,
                    refund,
                    new ResolveBillerService(catalog),
                    fee,
                    CheckFraud.standard(FraudLimits.defaults(), activity, blocks),
                    verification,
                    clock);
        }

        private static Biller createBiller() {
            Biller biller = new Biller("ELECTROCO", "ElectroCo");
            biller.addService(new BillerService(
                    "ELECTRICITY",
                    money("5.00"),
                    money("10000.00"),
                    List.of(new RequiredInputField("meterNumber", FieldType.NUMERIC, true))));
            return biller;
        }
    }

    private static final class TestGateway implements BillerGatewayPort {
        private final BillerSubmissionResult.Outcome outcome;
        private int submitCount;

        private TestGateway(BillerSubmissionResult.Outcome outcome) {
            this.outcome = outcome;
        }

        @Override
        public BillInquiry inquireBill(String billerCode, String customerReference) {
            return new BillInquiry(money("350.00"), "OK");
        }

        @Override
        public BillerSubmissionResult submitPayment(
                String billerCode,
                String paymentReference,
                String customerReference,
                Money amount) {
            submitCount++;
            return new BillerSubmissionResult(outcome, "biller result");
        }

        @Override
        public BillerQueryResult queryPaymentStatus(String paymentReference) {
            return BillerQueryResult.UNKNOWN;
        }
    }

    private static final class TestWallet implements WalletPort {
        private int holdCount;
        private int captureCount;
        private int releaseCount;

        @Override
        public boolean holdFunds(UUID customerId, String paymentReference, Money amount) {
            holdCount++;
            return true;
        }

        @Override
        public boolean captureFunds(String paymentReference, Money amount) {
            captureCount++;
            return true;
        }

        @Override
        public boolean releaseFunds(String paymentReference, Money amount) {
            releaseCount++;
            return true;
        }

        @Override
        public boolean creditRefund(UUID refundRequestId, String paymentReference, Money amount) {
            return true;
        }
    }

    private static final class InMemoryPayments implements PaymentRepository {
        private final Map<String, Payment> byReference = new HashMap<>();

        @Override
        public Optional<Payment> findByIdempotencyKey(String key) {
            return byReference.values().stream()
                    .filter(payment -> payment.getIdempotencyKey().equals(key))
                    .findFirst();
        }

        @Override
        public Optional<Payment> findByReference(String reference) {
            return Optional.ofNullable(byReference.get(reference));
        }

        @Override
        public void save(Payment payment) {
            byReference.put(payment.getReference(), payment);
        }

        @Override
        public List<Payment> findByBillerCodeAndCreatedAtBetween(
                String billerCode, Instant startInclusive, Instant endExclusive) {
            return List.of();
        }

        @Override
        public Money totalPaidSince(String customerId, Instant since) {
            return Money.zero("EGP");
        }

        @Override
        public long countStartedSince(String customerId, Instant since) {
            return 0;
        }
    }
}
