package com.team24.blockmate.engine;

import static org.junit.Assert.*;

import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.LedgerEntry;
import com.team24.blockmate.engine.bill.UsageBill;
import com.team24.blockmate.model.BillCategory;
import com.team24.blockmate.model.BillKind;
import com.team24.blockmate.model.EntryType;
import com.team24.blockmate.model.UnitTimeline;

import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class LedgerServiceTest {
    private static final LocalDate FIRST = LocalDate.of(2026, 11, 1);
    private static final LocalDate LAST = LocalDate.of(2026, 11, 30);
    private final LedgerService service = new LedgerService();

    private UsageBill bill() {
        return new UsageBill(BillRecord.of(1, 508, BillKind.USAGE, BillCategory.ELECTRICITY,
                FIRST, LAST, 9000, 1, LAST, "Electricity"));
    }

    private UnitTimeline timeline(boolean cAway) {
        return new UnitTimeline() {
            @Override public List<Long> inResidencyOn(LocalDate d) {
                return Arrays.asList(1L, 2L, 3L);
            }
            @Override public List<Long> presentOn(LocalDate d) {
                if (cAway && !d.isBefore(LocalDate.of(2026, 11, 11))
                        && !d.isAfter(LocalDate.of(2026, 11, 20))) {
                    return Arrays.asList(1L, 2L);
                }
                return inResidencyOn(d);
            }
        };
    }

    @Test public void chargesAndPaymentsUseOppositeSignsAndBalanceToZero() {
        List<LedgerEntry> entries = new ArrayList<>(service.post(bill(), timeline(false), LAST));
        entries.add(LedgerEntry.of(508, EntryType.PAYMENT, 2, 1, 1000,
                null, 9L, LAST, "Paid"));
        Map<Long, Long> balances = service.netBalances(entries);
        assertEquals(-2000L, (long) balances.get(2L));
        assertEquals(-3000L, (long) balances.get(3L));
        assertEquals(5000L, (long) balances.get(1L));
        long sum = 0;
        for (long value : balances.values()) sum += value;
        assertEquals(0L, sum);
        assertEquals(2000L, (long) service.pairwise(entries).get(2L).get(1L));
    }

    @Test public void absenceAddsAdjustmentsAndSecondReconcileDoesNothing() {
        List<LedgerEntry> entries = new ArrayList<>(service.post(bill(), timeline(false), LAST));
        List<LedgerEntry> corrections = service.reconcile(bill(), timeline(true), entries,
                Collections.emptySet(), LAST, "C went away");
        assertEquals(2, corrections.size());
        entries.addAll(corrections);
        assertEquals(3500L, service.posted(1, 2, 1, entries));
        assertEquals(2000L, service.posted(1, 3, 1, entries));
        assertTrue(service.reconcile(bill(), timeline(true), entries,
                Collections.emptySet(), LAST, "Again").isEmpty());
    }

    @Test public void waiverSurvivesFurtherReconciliationAndReverseClearsAll() {
        List<LedgerEntry> entries = new ArrayList<>(service.post(bill(), timeline(false), LAST));
        entries.addAll(service.waive(bill(), 3, entries, LAST));
        assertEquals(0L, service.posted(1, 3, 1, entries));
        List<LedgerEntry> corrections = service.reconcile(bill(), timeline(true), entries,
                Collections.singleton(3L), LAST, "Timeline changed");
        entries.addAll(corrections);
        assertEquals(0L, service.posted(1, 3, 1, entries));
        entries.addAll(service.reverse(bill(), entries, LAST));
        assertEquals(0L, service.posted(1, 2, 1, entries));
        assertEquals(0L, service.posted(1, 3, 1, entries));
    }
}
