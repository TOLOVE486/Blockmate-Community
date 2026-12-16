package com.team24.blockmate.engine.bill;

import static org.junit.Assert.*;

import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.model.BillCategory;
import com.team24.blockmate.model.BillKind;
import com.team24.blockmate.model.UnitTimeline;

import org.junit.Test;
import java.time.LocalDate;
import java.util.*;

public class SplitBreakdownTest {
    private static final LocalDate NOV1 = LocalDate.of(2026, 11, 1);

    private static BillRecord record(long cents) {
        return BillRecord.of(1, 508, BillKind.USAGE, BillCategory.ELECTRICITY,
                NOV1, NOV1.plusDays(29), cents, 1, NOV1, null);
    }

    @Test public void consecutiveIntervalsHaveCorrectDatesDaysAndPeople() {
        UnitTimeline t = absentTenDays();
        SplitBreakdown b = SplitBreakdown.of(new UsageBill(record(9000)), t);
        assertEquals(3, b.getIntervals().size());
        assertEquals(NOV1, b.getIntervals().get(0).from);
        assertEquals(NOV1.plusDays(9), b.getIntervals().get(0).to);
        assertEquals(10L, b.getIntervals().get(1).days);
        assertEquals(Arrays.asList(1L, 2L), b.getIntervals().get(1).peopleIds);
        assertEquals(NOV1.plusDays(20), b.getIntervals().get(2).from);
        assertEquals(NOV1.plusDays(29), b.getIntervals().get(2).to);
    }

    @Test public void sumOfIntervalCentsExactlyMatchesFinalSharesEvenWithRounding() {
        SplitBreakdown b = SplitBreakdown.of(new UsageBill(record(9001)), absentTenDays());
        Map<Long, Long> byPerson = new TreeMap<>();
        for (SplitBreakdown.Interval span : b.getIntervals()) {
            for (Map.Entry<Long, Long> amount : span.centsPerPerson.entrySet()) {
                byPerson.merge(amount.getKey(), amount.getValue(), Long::sum);
            }
        }
        assertEquals(b.getShares(), byPerson);
        long sum = 0;
        for (long cents : byPerson.values()) sum += cents;
        assertEquals(9001L, sum);
    }

    private static UnitTimeline absentTenDays() {
        return new UnitTimeline() {
            @Override public List<Long> inResidencyOn(LocalDate d) {
                return Arrays.asList(1L, 2L, 3L);
            }
            @Override public List<Long> presentOn(LocalDate d) {
                return !d.isBefore(NOV1.plusDays(10)) && !d.isAfter(NOV1.plusDays(19))
                        ? Arrays.asList(1L, 2L) : Arrays.asList(1L, 2L, 3L);
            }
        };
    }
}
