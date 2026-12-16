package com.team24.blockmate.engine.bill;

import static org.junit.Assert.*;

import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.model.BillCategory;
import com.team24.blockmate.model.BillKind;
import com.team24.blockmate.model.UnitTimeline;

import org.junit.Test;
import java.time.LocalDate;
import java.util.*;

/** Bill splitting examples, fallback rules and shared expenses. */
public class BillSplittingTest {
    private static final LocalDate NOV1 = LocalDate.of(2026, 11, 1);
    private static final LocalDate NOV30 = LocalDate.of(2026, 11, 30);

    private static BillRecord bill(BillKind kind, long cents, long payer,
                                   LocalDate start, LocalDate end) {
        BillCategory category = kind == BillKind.USAGE ? BillCategory.ELECTRICITY :
                kind == BillKind.TENANCY ? BillCategory.INTERNET : BillCategory.GROCERIES;
        return BillRecord.of(11, 508, kind, category, start, end, cents,
                payer, NOV1, "Test bill");
    }

    private static class Timeline implements UnitTimeline {
        private final List<Long> occupants;
        private final LocalDate lastDayC;
        private final LocalDate awayFrom;
        private final LocalDate awayTo;
        Timeline(List<Long> occupants, LocalDate lastDayC, LocalDate awayFrom, LocalDate awayTo) {
            this.occupants = occupants;
            this.lastDayC = lastDayC;
            this.awayFrom = awayFrom;
            this.awayTo = awayTo;
        }
        @Override public List<Long> inResidencyOn(LocalDate d) {
            List<Long> out = new ArrayList<>(occupants);
            if (lastDayC != null && d.isAfter(lastDayC)) out.remove(3L);
            return out;
        }
        @Override public List<Long> presentOn(LocalDate d) {
            List<Long> out = new ArrayList<>(inResidencyOn(d));
            if (awayFrom != null && !d.isBefore(awayFrom) && !d.isAfter(awayTo)) out.remove(3L);
            return out;
        }
    }
    private static UnitTimeline abc(LocalDate movedOut, LocalDate awayFrom, LocalDate awayTo) {
        return new Timeline(Arrays.asList(1L,2L,3L), movedOut, awayFrom, awayTo);
    }
    private static void shares(Map<Long, Long> actual, long a, long b, long c) {
        assertEquals(Long.valueOf(a), actual.get(1L));
        assertEquals(Long.valueOf(b), actual.get(2L));
        assertEquals(Long.valueOf(c), actual.get(3L));
        long total = 0;
        for (Long value : actual.values()) total += value;
        assertEquals(a + b + c, total);
    }

    @Test public void example1UsageCAbsentForTenDays() {
        Bill b = BillFactory.from(bill(BillKind.USAGE, 9000, 1, NOV1, NOV30),
                Collections.emptyList());
        shares(b.computeShares(abc(null, NOV1.plusDays(10), NOV1.plusDays(19))),
                3500, 3500, 2000);
        assertTrue(b instanceof UsageBill);
    }

    @Test public void example2TenancyCLeavesOnTwentieth() {
        Bill b = BillFactory.from(bill(BillKind.TENANCY, 6000, 1, NOV1, NOV30),
                Collections.emptyList());
        shares(b.computeShares(abc(NOV1.plusDays(19), null, null)),
                2334, 2333, 1333);
        assertTrue(b instanceof TenancyBill);
    }

    @Test public void tenancyBillIgnoresAbsences() {
        Bill b = new TenancyBill(bill(BillKind.TENANCY, 300, 1, NOV1, NOV1));
        shares(b.computeShares(abc(null, NOV1, NOV1)), 100, 100, 100);
    }

    @Test public void tenancyVacancyFallsBackToPayer() {
        Bill b = new TenancyBill(bill(BillKind.TENANCY, 110, 9, NOV1, NOV1));
        assertEquals(Collections.singletonMap(9L, 110L),
                b.computeShares(new Timeline(Collections.emptyList(), null, null, null)));
    }

    @Test public void usageAllAwayFallsBackToPeopleInResidency() {
        UnitTimeline t = new UnitTimeline() {
            @Override public List<Long> inResidencyOn(LocalDate d) { return Arrays.asList(1L, 2L); }
            @Override public List<Long> presentOn(LocalDate d) { return Collections.emptyList(); }
        };
        Bill b = new UsageBill(bill(BillKind.USAGE, 101, 9, NOV1, NOV1));
        assertEquals(Long.valueOf(51), b.computeShares(t).get(1L));
        assertEquals(Long.valueOf(50), b.computeShares(t).get(2L));
    }

    @Test public void usageVacantUnitFallsBackToPayer() {
        Bill b = new UsageBill(bill(BillKind.USAGE, 111, 9, NOV1, NOV1));
        assertEquals(Collections.singletonMap(9L, 111L),
                b.computeShares(new Timeline(Collections.emptyList(), null, null, null)));
    }

    @Test public void billEntirelyAfterMoveOutExcludesMovedResident() {
        Bill b = new TenancyBill(bill(BillKind.TENANCY, 600, 1, NOV1.plusDays(20), NOV30));
        Map<Long, Long> actual = b.computeShares(abc(NOV1.plusDays(19), null, null));
        assertEquals(Long.valueOf(300), actual.get(1L));
        assertEquals(Long.valueOf(300), actual.get(2L));
        assertFalse(actual.containsKey(3L));
    }

    private static BillParticipant person(long id, Long custom) {
        BillParticipant p = BillParticipant.of(11, id);
        p.customAmountCents = custom;
        return p;
    }

    @Test public void sharedExpenseEqualSplitWithoutPayerAsParticipant() {
        Bill b = BillFactory.from(bill(BillKind.SHARED, 101, 9, NOV1, NOV1),
                Arrays.asList(person(3, null), person(1, null)));
        assertEquals(Long.valueOf(51), b.computeShares(null).get(1L));
        assertEquals(Long.valueOf(50), b.computeShares(null).get(3L));
        assertFalse(b.computeShares(null).containsKey(9L));
    }

    @Test public void sharedExpenseCustomAmountsAreExact() {
        Bill b = BillFactory.from(bill(BillKind.SHARED, 4500, 1, NOV1, NOV1),
                Arrays.asList(person(3, 1000L), person(2, 0L), person(1, 3500L)));
        assertEquals(Long.valueOf(3500), b.computeShares(null).get(1L));
        assertEquals(Long.valueOf(0), b.computeShares(null).get(2L));
        assertEquals(Long.valueOf(1000), b.computeShares(null).get(3L));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsPartiallyCustomExpenses() {
        BillFactory.from(bill(BillKind.SHARED, 4500, 1, NOV1, NOV1),
                Arrays.asList(person(1, 4500L), person(2, null)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsPeriodLongerThan92Days() {
        BillFactory.from(bill(BillKind.USAGE, 100, 1, NOV1, NOV1.plusDays(92)),
                Collections.emptyList());
    }
}
