package com.team24.blockmate.util;

/**
 * Formats money for display. Money is always stored as {@code long} cents (CLAUDE.md rule 4),
 * so this never touches floating point.
 */
public final class Money {

    private Money() {
    }

    /** 1230 -> "$12.30", 105000 -> "$1,050.00", -5 -> "-$0.05". */
    public static String format(long cents) {
        // abs() of each part instead of negating the input, so Long.MIN_VALUE cannot overflow.
        long dollars = Math.abs(cents / 100);
        long rest = Math.abs(cents % 100);
        String sign = cents < 0 ? "-" : "";
        return sign + "$" + groupThousands(dollars) + "." + (rest < 10 ? "0" : "") + rest;
    }

    private static String groupThousands(long n) {
        String digits = Long.toString(n);
        StringBuilder out = new StringBuilder();
        int firstGroup = digits.length() % 3;
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (i - firstGroup) % 3 == 0) {
                out.append(',');
            }
            out.append(digits.charAt(i));
        }
        return out.toString();
    }
}
