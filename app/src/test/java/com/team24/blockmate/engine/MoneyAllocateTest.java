package com.team24.blockmate.engine;

import static org.junit.Assert.*;
import org.junit.Test;
import java.util.*;

/** Integer-cent allocation tests. */
public class MoneyAllocateTest {
    private static Map<Long, Long> weights(long... pairs) {
        Map<Long, Long> w = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) w.put(pairs[i], pairs[i+1]);
        return w;
    }

    @Test public void tieOneCentGoesToSmallerIdNotInputOrder() {
        assertEquals(weights(1, 1, 2, 0), Money.allocate(1, weights(2, 1, 1, 1)));
    }

    @Test public void largestRemainderPreservesWholeBill() {
        Map<Long, Long> actual = Money.allocate(6000, weights(3, 5600, 1, 9800, 2, 9800));
        assertEquals(weights(1, 2334, 2, 2333, 3, 1333), actual);
        assertEquals(6000L, total(actual));
    }

    @Test public void zeroWeightGetsNoShareAndZeroAmountWorks() {
        assertEquals(weights(1, 10, 2, 0), Money.allocate(10, weights(2, 0, 1, 840)));
        assertEquals(weights(1, 0, 2, 0), Money.allocate(0, weights(1, 2, 2, 1)));
    }

    @Test public void largeCentsCanBeAllocatedWithoutSimpleMultiplicationOverflow() {
        Map<Long, Long> actual = Money.allocate(Long.MAX_VALUE, weights(1, 1, 2, 1));
        assertEquals(Long.MAX_VALUE/2 + 1, (long) actual.get(1L));
        assertEquals(Long.MAX_VALUE/2, (long) actual.get(2L));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsZeroWeights() { Money.allocate(5, weights(1, 0, 2, 0)); }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNegativeMoney() { Money.allocate(-1, weights(1, 1)); }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNegativeWeight() { Money.allocate(1, weights(1, -2)); }

    private static long total(Map<Long, Long> shares) {
        long sum = 0;
        for (long s : shares.values()) sum += s;
        return sum;
    }
}
