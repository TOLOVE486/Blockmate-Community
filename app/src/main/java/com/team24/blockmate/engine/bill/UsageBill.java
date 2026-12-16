package com.team24.blockmate.engine.bill;

import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.model.UnitTimeline;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Electricity/water/gas: each day goes to people present; if none, people in residency;
 * if the unit is truly vacant, the payer. O(D·(R+A) + R log R).
 */
public final class UsageBill extends Bill {

    public UsageBill(BillRecord record) {
        super(record);
    }

    @Override
    public Map<Long, Long> computeShares(UnitTimeline timeline) {
        return allocateDaily(timeline);
    }

    @Override
    List<Long> peopleOn(UnitTimeline timeline, LocalDate day) {
        List<Long> people = timeline.presentOn(day);
        if (people == null || people.isEmpty()) {
            people = timeline.inResidencyOn(day);
        }
        if (people == null || people.isEmpty()) {
            people = Collections.singletonList(record.payerId);
        }
        return sortedPeople(people, day);
    }
}
