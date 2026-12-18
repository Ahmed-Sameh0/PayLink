package com.paylink.reconciliation.domain;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.paylink.shared.domain.Money;

/**
 * Parses the settlement CSV: header "reference,amount,status", then one line per payment.
 * status is PAID or FAILED. A bad line never stops the run; it is reported and skipped.
 */
public final class SettlementFileParser {

    private static final String CURRENCY = "EGP";

    private SettlementFileParser() {
    }

    public static ParsedSettlement parse(Reader source) {
        List<SettlementRecord> records = new ArrayList<>();
        List<String> unreadable = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(source)) {
            String line = reader.readLine();
            int lineNumber = 1;
            if (line != null && !line.toLowerCase(Locale.ROOT).startsWith("reference")) {
                // no header: treat the first line as data
                readLine(line, lineNumber, records, unreadable);
            }
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (!line.isBlank()) {
                    readLine(line, lineNumber, records, unreadable);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new ParsedSettlement(records, unreadable);
    }

    private static void readLine(String line, int lineNumber,
            List<SettlementRecord> records, List<String> unreadable) {
        String[] parts = line.split(",", -1);
        try {
            if (parts.length != 3 || parts[0].isBlank()) {
                throw new IllegalArgumentException("expected 3 columns");
            }
            BigDecimal amount = new BigDecimal(parts[1].trim());
            SettlementResult result = SettlementResult.valueOf(parts[2].trim().toUpperCase(Locale.ROOT));
            records.add(new SettlementRecord(parts[0].trim(), new Money(amount, CURRENCY), result));
        } catch (IllegalArgumentException e) {
            unreadable.add("line " + lineNumber + ": " + line);
        }
    }
}
