package com.team24.blockmate.data.repo;

import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.model.BillCategory;
import com.team24.blockmate.model.BillKind;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class BillValidatorTest {

    private static final LocalDate D = LocalDate.of(2026, 11, 1);

    private static BillRecord usage(LocalDate end, long cents) {
        return BillRecord.of(0, 508, BillKind.USAGE, BillCategory.ELECTRICITY, D, end, cents, 1, D, null);
    }

    private static BillRecord shared(long cents) {
        return BillRecord.of(0, 508, BillKind.SHARED, BillCategory.GROCERIES, D, D, cents, 1, D, null);
    }

    private static BillParticipant part(long person, Long custom) {
        BillParticipant p = BillParticipant.of(0, person);
        p.customAmountCents = custom;
        return p;
    }

    @Test
    public void ninetyTwoDaysIsAllowed() {
        BillValidator.validate(usage(D.plusDays(91), 100), Collections.emptyList());
    }

    @Test(expected = IllegalArgumentException.class)
    public void ninetyThreeDaysIsRejected() {
        BillValidator.validate(usage(D.plusDays(92), 100), Collections.emptyList());
    }

    @Test(expected = IllegalArgumentException.class)
    public void zeroAmountIsRejected() {
        BillValidator.validate(usage(D, 0), Collections.emptyList());
    }

    @Test
    public void customAmountsThatAddUpAreAccepted() {
        List<BillParticipant> parts = Arrays.asList(part(1, 3000L), part(2, 1500L));
        BillValidator.validate(shared(4500), parts);
    }

    @Test(expected = IllegalArgumentException.class)
    public void customAmountsThatDoNotAddUpAreRejected() {
        BillValidator.validate(shared(4500), Arrays.asList(part(1, 3000L), part(2, 1000L)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void partlyCustomAmountsAreRejected() {
        BillValidator.validate(shared(4500), Arrays.asList(part(1, 3000L), part(2, null)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void duplicateParticipantIsRejected() {
        BillValidator.validate(shared(4500), Arrays.asList(part(1, null), part(1, null)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void sharedExpenseSpanningDaysIsRejected() {
        BillRecord b = shared(4500);
        b.periodEnd = D.plusDays(1);
        BillValidator.validate(b, Collections.singletonList(part(1, null)));
    }
}
