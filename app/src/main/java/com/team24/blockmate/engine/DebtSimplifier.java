package com.team24.blockmate.engine;

import java.math.BigInteger;
import java.util.*;

/**
 * Greedy largest-credit/largest-debt matching with two priority queues.
 * O(n log n) time, O(n) space and at most n-1 transfers; not a minimum-transfer solver.
 */
public final class DebtSimplifier {
    private DebtSimplifier() { }

    private static final class Balance {
        final long id;
        final long cents;
        Balance(long id, long cents) { this.id = id; this.cents = cents; }
    }

    public static List<Transfer> simplify(Map<Long, Long> net) {
        if (net == null) throw new IllegalArgumentException("Balances required");
        Comparator<Balance> order = Comparator.comparingLong((Balance b) -> b.cents).reversed()
                .thenComparingLong(b -> b.id);
        PriorityQueue<Balance> credits = new PriorityQueue<>(order);
        PriorityQueue<Balance> debts = new PriorityQueue<>(order);
        BigInteger total = BigInteger.ZERO;
        for (Map.Entry<Long, Long> entry : net.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null || entry.getValue() == Long.MIN_VALUE)
                throw new IllegalArgumentException("Invalid balance");
            long cents = entry.getValue();
            total = total.add(BigInteger.valueOf(cents));
            if (cents > 0) credits.add(new Balance(entry.getKey(), cents));
            if (cents < 0) debts.add(new Balance(entry.getKey(), -cents));
        }
        if (total.signum() != 0) throw new IllegalArgumentException("Balances must sum to zero");
        List<Transfer> result = new ArrayList<>();
        while (!credits.isEmpty() && !debts.isEmpty()) {
            Balance c = credits.remove(), d = debts.remove();
            long cents = Math.min(c.cents, d.cents);
            result.add(new Transfer(d.id, c.id, cents));
            if (c.cents > cents) credits.add(new Balance(c.id, c.cents - cents));
            if (d.cents > cents) debts.add(new Balance(d.id, d.cents - cents));
        }
        return result;
    }
}
