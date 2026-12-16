package com.team24.blockmate.engine.bill;

import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.model.UnitTimeline;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Internet and other residency-based bills: absences do not reduce a person's share.
 * O(D·(R+A) + R log R) including the timeline and final largest-remainder allocation.
 */
public final class TenancyBill extends Bill {

    public TenancyBill(BillRecord record) {
        super(record);
    }

    @Override
    public Map<Long, Long> computeShares(UnitTimeline timeline) {
        return allocateDaily(timeline);
    }

    @Override
    List<Long> peopleOn(UnitTimeline timeline, LocalDate day) {
        List<Long> residents = timeline.inResidencyOn(day);
        if (residents == null || residents.isEmpty()) {
            residents = Collections.singletonList(record.payerId);
        }
        return sortedPeople(residents, day);
    }
}
