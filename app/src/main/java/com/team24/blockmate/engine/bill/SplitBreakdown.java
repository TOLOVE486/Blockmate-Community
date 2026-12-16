package com.team24.blockmate.engine.bill;

import com.team24.blockmate.engine.Money;
import com.team24.blockmate.model.UnitTimeline;
import com.team24.blockmate.model.BillKind;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Groups consecutive days with identical sharers into presentation intervals. Each person's
 * final allocated share is distributed across their intervals proportionally to their exact
 * 840/k weights. Thus interval cents add back to computeShares exactly, without floating point.
 * O(D·(R+A) + R·I log I) where I is the number of consecutive intervals (I <= D <= 92).
 */
public final class SplitBreakdown {

    public static final class Interval {
        public final LocalDate from;
        public final LocalDate to;
        public final long days;
        public final List<Long> peopleIds;
        public final Map<Long, Long> centsPerPerson;

        private Interval(LocalDate from, LocalDate to, List<Long> people) {
            this.from = from;
            this.to = to;
            this.days = ChronoUnit.DAYS.between(from, to) + 1;
            this.peopleIds = Collections.unmodifiableList(new ArrayList<>(people));
            this.centsPerPerson = new TreeMap<>();
        }

        private Interval(LocalDate from, LocalDate to, List<Long> people, Map<Long, Long> cents) {
            this.from = from;
            this.to = to;
            this.days = ChronoUnit.DAYS.between(from, to) + 1;
            this.peopleIds = Collections.unmodifiableList(new ArrayList<>(people));
            this.centsPerPerson = Collections.unmodifiableMap(new TreeMap<>(cents));
        }
    }

    private final List<Interval> intervals;
    private final Map<Long, Long> shares;

    private SplitBreakdown(List<Interval> intervals, Map<Long, Long> shares) {
        this.intervals = Collections.unmodifiableList(new ArrayList<>(intervals));
        this.shares = Collections.unmodifiableMap(new TreeMap<>(shares));
    }

    public List<Interval> getIntervals() {
        return intervals;
    }

    public Map<Long, Long> getShares() {
        return shares;
    }

    public static SplitBreakdown of(Bill bill, UnitTimeline timeline) {
        if (bill == null) {
            throw new IllegalArgumentException("Bill is required");
        }
        Map<Long, Long> shares = bill.computeShares(timeline);
        List<Interval> drafts = new ArrayList<>();
        LocalDate start = bill.record.periodStart;
        LocalDate end = bill.record.periodEnd;

        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            List<Long> people = bill.peopleOn(timeline, day);
            if (!drafts.isEmpty()) {
                Interval prev = drafts.get(drafts.size() - 1);
                if (prev.peopleIds.equals(people) && prev.to.plusDays(1).equals(day)) {
                    drafts.set(drafts.size() - 1, new Interval(prev.from, day, people));
                    continue;
                }
            }
            drafts.add(new Interval(day, day, people));
        }

        List<Map<Long, Long>> byInterval = new ArrayList<>();
        for (int i = 0; i < drafts.size(); i++) {
            byInterval.add(new TreeMap<>());
        }

        // A shared expense always occupies one interval, including any custom amounts.
        if (bill.record.kind == BillKind.SHARED) {
            byInterval.get(0).putAll(shares);
        } else {
            for (Map.Entry<Long, Long> share : shares.entrySet()) {
                Map<Long, Long> intervalWeights = new LinkedHashMap<>();
                for (int i = 0; i < drafts.size(); i++) {
                    Interval span = drafts.get(i);
                    if (span.peopleIds.contains(share.getKey())) {
                        intervalWeights.put((long) i, Math.multiplyExact(span.days, 840 / span.peopleIds.size()));
                    }
                }
                Map<Long, Long> intervalMoney = Money.allocate(share.getValue(), intervalWeights);
                for (Map.Entry<Long, Long> portion : intervalMoney.entrySet()) {
                    byInterval.get(portion.getKey().intValue()).put(share.getKey(), portion.getValue());
                }
            }
        }

        List<Interval> result = new ArrayList<>();
        for (int i = 0; i < drafts.size(); i++) {
            Interval span = drafts.get(i);
            result.add(new Interval(span.from, span.to, span.peopleIds, byInterval.get(i)));
        }
        return new SplitBreakdown(result, shares);
    }
}
