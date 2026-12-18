package com.paylink.reconciliation.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.StringReader;
import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class SettlementFileParserTest {

    @Test
    void parsesRecordsAfterTheHeader() {
        ParsedSettlement parsed = SettlementFileParser.parse(new StringReader(
                "reference,amount,status\nPAY-1,350.00,PAID\nPAY-2,90.50,failed\n"));

        assertEquals(2, parsed.records().size());
        assertEquals("PAY-1", parsed.records().get(0).paymentReference());
        assertEquals(0, new BigDecimal("350.00").compareTo(parsed.records().get(0).amount().getAmount()));
        assertEquals(SettlementResult.FAILED, parsed.records().get(1).result());
        assertEquals(0, parsed.unreadableLines().size());
    }

    @Test
    void badLinesAreReportedAndSkippedWithoutStoppingTheRun() {
        ParsedSettlement parsed = SettlementFileParser.parse(new StringReader(
                "reference,amount,status\nPAY-1,350.00,PAID\nPAY-2,abc,PAID\nPAY-3,10.00\nPAY-4,10.00,MAYBE\n\nPAY-5,5.00,PAID"));

        assertEquals(2, parsed.records().size());
        assertEquals(3, parsed.unreadableLines().size());
        assertEquals("line 3: PAY-2,abc,PAID", parsed.unreadableLines().get(0));
    }

    @Test
    void fileWithoutHeaderStillParses() {
        ParsedSettlement parsed = SettlementFileParser.parse(new StringReader("PAY-1,10.00,PAID"));
        assertEquals(1, parsed.records().size());
    }

    @Test
    void emptyFileGivesNoRecords() {
        ParsedSettlement parsed = SettlementFileParser.parse(new StringReader(""));
        assertEquals(0, parsed.records().size());
    }
}
