package com.paylink.catalog.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.paylink.catalog.application.ports.BillerCatalogRepository;
import com.paylink.catalog.application.ports.CatalogAuditPort;
import com.paylink.catalog.domain.Biller;
import com.paylink.catalog.domain.BillerService;
import com.paylink.catalog.domain.FieldType;
import com.paylink.catalog.domain.InvalidBillerRequestException;
import com.paylink.catalog.domain.RequiredInputField;
import com.paylink.shared.domain.Money;

class CatalogTest {

    static class InMemoryCatalog implements BillerCatalogRepository {
        final Map<String, Biller> billers = new LinkedHashMap<>();

        @Override
        public Optional<Biller> findByCode(String code) {
            return Optional.ofNullable(billers.get(code));
        }

        @Override
        public List<Biller> findAll() {
            return new ArrayList<>(billers.values());
        }

        @Override
        public void save(Biller biller) {
            billers.put(biller.getCode(), biller);
        }
    }

    private InMemoryCatalog repository;
    private final List<String> audit = new ArrayList<>();
    private ManageBillers manage;
    private BrowseCatalog browse;
    private ResolveBillerService resolve;

    private static Money egp(String value) {
        return new Money(new BigDecimal(value), "EGP");
    }

    private static BillerService electricity() {
        return new BillerService("ELECTRICITY", egp("5"), egp("10000"),
                List.of(new RequiredInputField("meterNumber", FieldType.NUMERIC, true)));
    }

    @BeforeEach
    void setUp() {
        repository = new InMemoryCatalog();
        CatalogAuditPort auditPort = (actor, action, biller, reason) ->
                audit.add(actor + "|" + action + "|" + biller + "|" + reason);
        manage = new ManageBillers(repository, auditPort);
        browse = new BrowseCatalog(repository);
        resolve = new ResolveBillerService(repository);

        manage.register("admin-1", "ELECTROCO", "ElectroCo", "launch");
        manage.addService("admin-1", "ELECTROCO", electricity(), "launch");
    }

    @Test
    void customerSeesActiveBillersWithRequiredFields() {
        manage.register("admin-1", "AQUACO", "AquaCo", "launch");
        manage.disable("admin-1", "AQUACO", "maintenance");

        List<Biller> visible = browse.listActiveBillers();

        assertEquals(1, visible.size());
        assertEquals("ELECTROCO", visible.get(0).getCode());
        assertEquals("meterNumber",
                visible.get(0).findService("ELECTRICITY").orElseThrow().getRequiredFields().get(0).name());
    }

    @Test
    void validRequestResolvesTheService() {
        BillerService service = resolve.execute("ELECTROCO", "ELECTRICITY",
                Map.of("meterNumber", "12345678"), egp("350.00"));
        assertEquals("ELECTRICITY", service.getServiceType());
    }

    @Test
    void missingRequiredFieldIsRejected() {
        InvalidBillerRequestException e = assertThrows(InvalidBillerRequestException.class,
                () -> resolve.execute("ELECTROCO", "ELECTRICITY", Map.of(), egp("350.00")));
        assertEquals("MISSING_FIELD", e.getCode());
    }

    @Test
    void nonNumericMeterNumberIsRejected() {
        InvalidBillerRequestException e = assertThrows(InvalidBillerRequestException.class,
                () -> resolve.execute("ELECTROCO", "ELECTRICITY", Map.of("meterNumber", "12ab"), egp("350.00")));
        assertEquals("INVALID_FIELD", e.getCode());
    }

    @Test
    void amountBoundariesAreInclusive() {
        Map<String, String> inputs = Map.of("meterNumber", "1");
        resolve.execute("ELECTROCO", "ELECTRICITY", inputs, egp("5.00"));
        resolve.execute("ELECTROCO", "ELECTRICITY", inputs, egp("10000.00"));
        assertEquals("AMOUNT_OUT_OF_RANGE", assertThrows(InvalidBillerRequestException.class,
                () -> resolve.execute("ELECTROCO", "ELECTRICITY", inputs, egp("4.99"))).getCode());
        assertEquals("AMOUNT_OUT_OF_RANGE", assertThrows(InvalidBillerRequestException.class,
                () -> resolve.execute("ELECTROCO", "ELECTRICITY", inputs, egp("10000.01"))).getCode());
    }

    @Test
    void disabledBillerRejectsNewPayments() {
        manage.disable("admin-1", "ELECTROCO", "outage");
        InvalidBillerRequestException e = assertThrows(InvalidBillerRequestException.class,
                () -> resolve.execute("ELECTROCO", "ELECTRICITY", Map.of("meterNumber", "1"), egp("50")));
        assertEquals("BILLER_DISABLED", e.getCode());
    }

    @Test
    void disabledServiceRejectsNewPayments() {
        manage.disableService("admin-1", "ELECTROCO", "ELECTRICITY", "bug");
        InvalidBillerRequestException e = assertThrows(InvalidBillerRequestException.class,
                () -> resolve.execute("ELECTROCO", "ELECTRICITY", Map.of("meterNumber", "1"), egp("50")));
        assertEquals("SERVICE_DISABLED", e.getCode());
    }

    @Test
    void reEnablingABillerAllowsPaymentsAgain() {
        manage.disable("admin-1", "ELECTROCO", "outage");
        manage.enable("admin-1", "ELECTROCO", "recovered");
        resolve.execute("ELECTROCO", "ELECTRICITY", Map.of("meterNumber", "1"), egp("50"));
    }

    @Test
    void unknownBillerIsReported() {
        assertThrows(BillerNotFoundException.class,
                () -> resolve.execute("NOPE", "ELECTRICITY", Map.of(), egp("50")));
    }

    @Test
    void duplicateBillerCodeIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> manage.register("admin-1", "ELECTROCO", "Again", "oops"));
    }

    @Test
    void minimumCannotExceedMaximum() {
        assertThrows(IllegalArgumentException.class,
                () -> new BillerService("X", egp("100"), egp("10"), List.of()));
    }

    @Test
    void everyAdminActionIsAudited() {
        manage.rename("admin-2", "ELECTROCO", "ElectroCo Egypt", "rebrand");
        manage.disable("admin-2", "ELECTROCO", "outage");

        assertTrue(audit.contains("admin-2|BILLER_RENAMED|ELECTROCO|rebrand"));
        assertTrue(audit.contains("admin-2|BILLER_DISABLED|ELECTROCO|outage"));
        assertTrue(audit.contains("admin-1|BILLER_REGISTERED|ELECTROCO|launch"));
        assertTrue(audit.contains("admin-1|SERVICE_ADDED:ELECTRICITY|ELECTROCO|launch"));
    }
}
