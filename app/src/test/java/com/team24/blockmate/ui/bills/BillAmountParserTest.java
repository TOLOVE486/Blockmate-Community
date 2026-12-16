package com.team24.blockmate.ui.bills;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

public class BillAmountParserTest {
    @Test public void oneDecimalPlaceMeansTensOfCents() {
        assertEquals(1230, BillAmountParser.parseCents("12.3"));
    }

    @Test public void twoDecimalPlaces() {
        assertEquals(1234, BillAmountParser.parseCents("12.34"));
        assertEquals(1, BillAmountParser.parseCents("0.01"));
        assertEquals(100, BillAmountParser.parseCents("1"));
    }

    @Test public void trimsWhitespace() {
        assertEquals(1203, BillAmountParser.parseCents(" 12.03 "));
    }

    @Test public void allowsLargeValidIntegerCents() {
        assertEquals(Long.MAX_VALUE, BillAmountParser.parseCents("92233720368547758.07"));
    }

    @Test public void rejectsMalformedAndZeroAmounts() {
        for (String bad : new String[] {null, "", " ", "0", "0.00", "12.345", ".5", "1.",
                "1,000", "$12.30", "-2.00", "+1", "1e2", "1 2", "92233720368547758.08"}) {
            try {
                BillAmountParser.parseCents(bad);
                fail("Accepted invalid amount: " + bad);
            } catch (IllegalArgumentException expected) {
                // Invalid input must never be silently rounded or interpreted as floating point.
            }
        }
    }
}
