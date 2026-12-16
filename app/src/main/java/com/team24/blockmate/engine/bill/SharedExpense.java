package com.team24.blockmate.engine.bill;

import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.engine.Money;
import com.team24.blockmate.model.UnitTimeline;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * One-day groceries/dining bill split among selected people, including optional custom cents.
 * Payer need not participate. O(R log R) for validation and deterministic splitting.
 */
public final class SharedExpense extends Bill {

    private final List<BillParticipant> participants;

    public SharedExpense(BillRecord record, List<BillParticipant> selected) {
        super(record);
        if (!record.periodStart.equals(record.periodEnd) || selected == null || selected.isEmpty()) {
            throw new IllegalArgumentException("Shared expenses need one date and participants");
        }
        participants = new ArrayList<>();
        HashSet<Long> seen = new HashSet<>();
        int customCount = 0;
        long customTotal = 0;
        for (BillParticipant selectedPerson : selected) {
            if (selectedPerson == null || !seen.add(selectedPerson.personId) ||
                    selectedPerson.customAmountCents != null && selectedPerson.customAmountCents < 0) {
                throw new IllegalArgumentException("Invalid shared expense participant");
            }
            if (selectedPerson.customAmountCents != null) {
                customCount++;
                customTotal = Math.addExact(customTotal, selectedPerson.customAmountCents);
            }
            participants.add(selectedPerson.copy());
        }
        if (customCount != 0 && customCount != participants.size()) {
            throw new IllegalArgumentException("Specify an amount for everyone or no one");
        }
        if (customCount != 0 && customTotal != record.amountCents) {
            throw new IllegalArgumentException("Custom amounts must sum to the bill total");
        }
        participants.sort((a, b) -> Long.compare(a.personId, b.personId));
    }

    @Override
    public Map<Long, Long> computeShares(UnitTimeline timeline) {
        Map<Long, Long> amountsOrWeights = new TreeMap<>();
        boolean custom = participants.get(0).customAmountCents != null;
        for (BillParticipant p : participants) {
            amountsOrWeights.put(p.personId, custom ? p.customAmountCents : 1L);
        }
        return custom ? amountsOrWeights : Money.allocate(record.amountCents, amountsOrWeights);
    }

    @Override
    List<Long> peopleOn(UnitTimeline timeline, LocalDate day) {
        List<Long> ids = new ArrayList<>();
        for (BillParticipant p : participants) {
            ids.add(p.personId);
        }
        return Collections.unmodifiableList(ids);
    }
}
