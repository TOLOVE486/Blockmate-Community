package com.team24.blockmate.data.repo;

import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.model.BillKind;

import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Data rules checked before a bill is saved (design doc sections 3 and 8). */
public final class BillValidator {

    /** Longest billing period accepted; keeps per-day splitting small and catches typos in dates. */
    public static final int MAX_PERIOD_DAYS = 92;

    private BillValidator() {
    }

    /** @throws IllegalArgumentException with a message the UI can show */
    public static void validate(BillRecord bill, List<BillParticipant> participants) {
        if (bill.kind == null || bill.category == null) {
            throw new IllegalArgumentException("Choose a bill type.");
        }
        if (bill.amountCents <= 0) {
            throw new IllegalArgumentException("The amount must be more than $0.00.");
        }
        if (bill.periodStart == null || bill.periodEnd == null) {
            throw new IllegalArgumentException("Choose the bill's dates.");
        }
        if (bill.periodEnd.isBefore(bill.periodStart)) {
            throw new IllegalArgumentException("The end date is before the start date.");
        }
        long days = ChronoUnit.DAYS.between(bill.periodStart, bill.periodEnd) + 1;
        if (days > MAX_PERIOD_DAYS) {
            throw new IllegalArgumentException("A billing period can be at most " + MAX_PERIOD_DAYS + " days.");
        }
        Set<Long> seen = new HashSet<>();
        for (BillParticipant p : participants) {
            if (!seen.add(p.personId)) {
                throw new IllegalArgumentException("A person is listed twice.");
            }
        }
        if (bill.kind == BillKind.SHARED) {
            validateShared(bill, participants);
        } else {
            for (BillParticipant p : participants) {
                if (p.customAmountCents != null) {
                    throw new IllegalArgumentException("Custom amounts are only for shared expenses.");
                }
            }
        }
    }

    private static void validateShared(BillRecord bill, List<BillParticipant> participants) {
        if (!bill.periodStart.equals(bill.periodEnd)) {
            throw new IllegalArgumentException("A shared expense has a single date.");
        }
        if (participants.isEmpty()) {
            throw new IllegalArgumentException("Pick at least one person who shared this.");
        }
        int custom = 0;
        long sum = 0;
        for (BillParticipant p : participants) {
            if (p.customAmountCents != null) {
                if (p.customAmountCents < 0) {
                    throw new IllegalArgumentException("Amounts cannot be negative.");
                }
                custom++;
                sum += p.customAmountCents;
            }
        }
        if (custom > 0 && custom < participants.size()) {
            throw new IllegalArgumentException("Enter an amount for everyone, or for no one.");
        }
        if (custom > 0 && sum != bill.amountCents) {
            throw new IllegalArgumentException("The amounts must add up to the total.");
        }
    }
}
