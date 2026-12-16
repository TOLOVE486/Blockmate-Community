package com.team24.blockmate.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Allocates integer cents in proportion to integer weights, using Hamilton's largest-remainder
 * method. Ties go to the smaller person ID. Complexity: O(R log R) for R people.
 *
 * <p>This is deliberately distinct from {@code util.Money}, which formats prices for the UI.
 */
public final class Money {

    private Money() { }

    /**
     * @return a deterministic person-ID-ordered map of cents (including zero-weight people).
     * @throws IllegalArgumentException for negative amounts, missing/invalid weights or zero total weight
     * @throws ArithmeticException if an intermediate long overflows
     */
    public static Map<Long, Long> allocate(long amount, Map<Long, Long> weights) {
        if (amount < 0 || weights == null || weights.isEmpty()) {
            throw new IllegalArgumentException("Amount must be non-negative and weights non-empty");
        }
        Map<Long, Long> sorted = new TreeMap<>();
        long total = 0;
        for (Map.Entry<Long, Long> e : weights.entrySet()) {
            if (e.getKey() == null || e.getValue() == null || e.getValue() < 0) {
                throw new IllegalArgumentException("Each person must have a non-negative weight");
            }
            sorted.put(e.getKey(), e.getValue());
            total = Math.addExact(total, e.getValue());
        }
        if (total == 0) {
            throw new IllegalArgumentException("Total weight must be positive");
        }

        Map<Long, Long> result = new LinkedHashMap<>();
        Map<Long, Long> fractions = new TreeMap<>();
        long allocated = 0;
        for (Map.Entry<Long, Long> e : sorted.entrySet()) {
            // Quotient decomposition avoids overflow in (amount * weight) for ordinary large bills.
            // Here weight <= total, so (amount / total) * weight <= amount.
            long q = amount / total;
            long r = amount % total;
            long smallProduct = Math.multiplyExact(r, e.getValue());
            long base = Math.addExact(Math.multiplyExact(q, e.getValue()),
                    smallProduct / total);
            long fraction = smallProduct % total;
            result.put(e.getKey(), base);
            fractions.put(e.getKey(), fraction);
            allocated = Math.addExact(allocated, base);
        }

        long remaining = amount - allocated;
        List<Long> byRemainder = new ArrayList<>(sorted.keySet());
        byRemainder.sort((a, b) -> {
            int compare = Long.compare(fractions.get(b), fractions.get(a));
            return compare != 0 ? compare : Long.compare(a, b);
        });
        // For non-negative weights, the sum of fractional remainders is < R.
        for (int i = 0; i < remaining; i++) {
            long id = byRemainder.get(i);
            result.put(id, Math.addExact(result.get(id), 1L));
        }
        return result;
    }
}
