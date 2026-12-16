package com.team24.blockmate.ui.bills;

/**
 * Converts a decimal-dollar form field to integer cents without any floating-point arithmetic.
 * For an input of length N, validation and conversion are O(N) time and O(N) temporary space.
 */
public final class BillAmountParser {
    private BillAmountParser() { }

    public static long parseCents(String input) {
        if (input == null) throw new IllegalArgumentException("Amount is required");
        String value = input.trim();
        if (!value.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Use dollars and up to two decimal places, e.g. 12.30");
        }
        String[] parts = value.split("\\.", -1);
        try {
            long dollars = Long.parseLong(parts[0]);
            long cents = 0;
            if (parts.length > 1) {
                cents = Long.parseLong(parts[1]);
                if (parts[1].length() == 1) cents = Math.multiplyExact(cents, 10);
            }
            long result = Math.addExact(Math.multiplyExact(dollars, 100), cents);
            if (result <= 0) throw new IllegalArgumentException("Amount must be more than $0.00");
            return result;
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException("Amount is too large", e);
        }
    }
}
