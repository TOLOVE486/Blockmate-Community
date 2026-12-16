package com.team24.blockmate.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class MoneyTest {

    @Test
    public void formatsDollarsAndCents() {
        assertEquals("$12.30", Money.format(1230));
        assertEquals("$0.05", Money.format(5));
        assertEquals("$0.00", Money.format(0));
        assertEquals("$350.00", Money.format(35000));
    }

    @Test
    public void groupsThousands() {
        assertEquals("$1,050.00", Money.format(105000));
        assertEquals("$999.99", Money.format(99999));
        assertEquals("$1,234,567.89", Money.format(123456789));
    }

    @Test
    public void negativeAmountsKeepTheSignInFront() {
        assertEquals("-$144.24", Money.format(-14424));
        assertEquals("-$0.05", Money.format(-5));
    }

    @Test
    public void extremeValuesDoNotOverflow() {
        assertEquals("-$92,233,720,368,547,758.08", Money.format(Long.MIN_VALUE));
        assertEquals("$92,233,720,368,547,758.07", Money.format(Long.MAX_VALUE));
    }
}
