package com.team24.blockmate.engine;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class DebtSimplifierTest {
    @Test public void emptyAndZeroHaveNoTransfers() {
        assertTrue(DebtSimplifier.simplify(Collections.emptyMap()).isEmpty());
        assertTrue(DebtSimplifier.simplify(Map.of(1L, 0L, 2L, 0L)).isEmpty());
    }
    @Test public void largestFirstAndIdsBreakTies() {
        List<Transfer> result = DebtSimplifier.simplify(Map.of(1L, -100L, 2L, -100L, 3L, 200L));
        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).fromId);
        assertEquals(3L, result.get(0).toId);
        assertEquals(100L, result.get(0).cents);
    }
    @Test public void twoHundredRandomBalancesConserveMoney() {
        Random random = new Random(24);
        for (int trial = 0; trial < 200; trial++) {
            Map<Long, Long> net = new HashMap<>();
            long sum = 0;
            int n = 2 + random.nextInt(30);
            for (long id = 1; id < n; id++) {
                long value = random.nextInt(200001) - 100000;
                sum += value;
                net.put(id, value);
            }
            net.put((long)n, -sum);
            Map<Long, Long> remaining = new HashMap<>(net);
            List<Transfer> transfers = DebtSimplifier.simplify(net);
            assertTrue(transfers.size() <= n - 1);
            for (Transfer t : transfers) {
                assertTrue(t.cents > 0);
                remaining.put(t.fromId, remaining.get(t.fromId) + t.cents);
                remaining.put(t.toId, remaining.get(t.toId) - t.cents);
            }
            for (long value : remaining.values()) assertEquals(0, value);
        }
    }
    @Test(expected = IllegalArgumentException.class) public void rejectsUnbalancedInput() {
        DebtSimplifier.simplify(Map.of(1L, 12L));
    }
}
