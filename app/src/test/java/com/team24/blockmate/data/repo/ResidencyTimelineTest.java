package com.team24.blockmate.data.repo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.Person;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;

/** The two worked examples from design doc section 3, at the timeline level. */
public class ResidencyTimelineTest {

    private static final long A = 1;
    private static final long B = 2;
    private static final long C = 3;
    private static final LocalDate NOV_1 = LocalDate.of(2026, 11, 1);

    private static Person resident(long id, LocalDate moveOut) {
        return Person.resident(id, "P" + id, 508, NOV_1, moveOut, id == A, "en");
    }

    @Test
    public void example1AbsentResidentIsNotPresent() {
        ResidencyTimeline t = new ResidencyTimeline(
                Arrays.asList(resident(C, null), resident(A, null), resident(B, null)),
                Collections.singletonList(Absence.of(1, C, LocalDate.of(2026, 11, 11), LocalDate.of(2026, 11, 20))));
        assertEquals(Arrays.asList(A, B, C), t.presentOn(LocalDate.of(2026, 11, 10)));
        assertEquals(Arrays.asList(A, B), t.presentOn(LocalDate.of(2026, 11, 11)));
        assertEquals(Arrays.asList(A, B), t.presentOn(LocalDate.of(2026, 11, 20)));
        assertEquals(Arrays.asList(A, B, C), t.inResidencyOn(LocalDate.of(2026, 11, 15)));
        assertEquals(Arrays.asList(A, B, C), t.presentOn(LocalDate.of(2026, 11, 21)));
    }

    @Test
    public void example2MoveOutDayIsTheLastNight() {
        ResidencyTimeline t = new ResidencyTimeline(
                Arrays.asList(resident(A, null), resident(B, null), resident(C, LocalDate.of(2026, 11, 20))),
                Collections.emptyList());
        assertEquals(Arrays.asList(A, B, C), t.inResidencyOn(LocalDate.of(2026, 11, 20)));
        assertEquals(Arrays.asList(A, B), t.inResidencyOn(LocalDate.of(2026, 11, 21)));
    }

    @Test
    public void nobodyBeforeMoveIn() {
        ResidencyTimeline t = new ResidencyTimeline(Collections.singletonList(resident(A, null)), Collections.emptyList());
        assertTrue(t.inResidencyOn(NOV_1.minusDays(1)).isEmpty());
    }
}
