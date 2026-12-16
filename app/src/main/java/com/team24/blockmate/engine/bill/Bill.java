package com.team24.blockmate.engine.bill;

import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.engine.Money;
import com.team24.blockmate.model.UnitTimeline;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * An immutable view of a stored bill. Subclasses implement the different splitting policies.
 * Daily bills scan at most 92 days and 8 occupants: O(D·(R+A) + R log R) time, O(R) space,
 * where A is the absence lookup cost supplied by UnitTimeline.
 */
public abstract class Bill {

    private static final int MAX_DAYS = 92;
    private static final long DAILY_UNITS = 840;

    protected final BillRecord record;

    protected Bill(BillRecord source) {
        if (source == null || source.kind == null || source.category == null ||
                source.periodStart == null || source.periodEnd == null ||
                source.periodEnd.isBefore(source.periodStart) || source.amountCents <= 0) {
            throw new IllegalArgumentException("Invalid bill record");
        }
        long days = ChronoUnit.DAYS.between(source.periodStart, source.periodEnd) + 1;
        if (days > MAX_DAYS) {
            throw new IllegalArgumentException("A billing period cannot exceed 92 days");
        }
        record = source.copy();
    }

    public final BillRecord getRecord() {
        return record.copy();
    }

    /** Person ID -> amount owed in cents, including payer share. */
    public abstract Map<Long, Long> computeShares(UnitTimeline timeline);

    /**
     * Sorted IDs sharing this date (after the subclass's vacancy fallback). Used by the
     * UI's SplitBreakdown as well as the daily splitting algorithm.
     */
    abstract List<Long> peopleOn(UnitTimeline timeline, LocalDate day);

    protected static List<Long> sortedPeople(List<Long> ids, LocalDate day) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("No recipients supplied for " + day);
        }
        if (ids.size() > 8) {
            throw new IllegalArgumentException("A unit has at most 8 residents");
        }
        List<Long> sorted = new ArrayList<>(ids);
        if (sorted.contains(null) || new HashSet<>(sorted).size() != sorted.size()) {
            throw new IllegalArgumentException("Duplicate or null person on " + day);
        }
        Collections.sort(sorted);
        return Collections.unmodifiableList(sorted);
    }

    /** Accumulate the exact integer 840/k weights across all inclusive days. */
    protected final Map<Long, Long> dailyWeights(UnitTimeline timeline) {
        if (timeline == null) {
            throw new IllegalArgumentException("Timeline is required");
        }
        Map<Long, Long> weights = new TreeMap<>();
        for (LocalDate day = record.periodStart;
             !day.isAfter(record.periodEnd); day = day.plusDays(1)) {
            List<Long> people = peopleOn(timeline, day);
            long each = DAILY_UNITS / people.size();
            for (Long personId : people) {
                weights.put(personId, Math.addExact(weights.getOrDefault(personId, 0L), each));
            }
        }
        return weights;
    }

    protected final Map<Long, Long> allocateDaily(UnitTimeline timeline) {
        return Money.allocate(record.amountCents, dailyWeights(timeline));
    }
}
