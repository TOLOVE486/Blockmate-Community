package com.team24.blockmate.data.repo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.Person;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Collections;

public class AbsenceValidatorTest {

    private static final LocalDate IN = LocalDate.of(2026, 7, 1);
    private static final LocalDate OUT = LocalDate.of(2026, 12, 31);
    private final Person mia = Person.resident(2, "Mia", 508, IN, OUT, false, "en");

    private static Absence absence(long id, String from, String to) {
        return Absence.of(id, 2, LocalDate.parse(from), LocalDate.parse(to));
    }

    @Test
    public void absenceInsideResidencyIsAccepted() {
        AbsenceValidator.validate(mia, absence(0, "2026-08-01", "2026-08-14"), Collections.emptyList());
    }

    @Test(expected = IllegalArgumentException.class)
    public void endBeforeStartIsRejected() {
        AbsenceValidator.validate(mia, absence(0, "2026-08-14", "2026-08-01"), Collections.emptyList());
    }

    @Test(expected = IllegalArgumentException.class)
    public void afterMoveOutIsRejected() {
        AbsenceValidator.validate(mia, absence(0, "2026-12-20", "2027-01-05"), Collections.emptyList());
    }

    @Test(expected = IllegalArgumentException.class)
    public void touchingAnotherAbsenceIsAnOverlap() {
        AbsenceValidator.validate(mia, absence(0, "2026-08-14", "2026-08-20"),
                Collections.singletonList(absence(1, "2026-08-01", "2026-08-14")));
    }

    @Test(expected = IllegalArgumentException.class)
    public void landlordCannotRegisterAbsence() {
        Person landlord = Person.landlord(2, "Grace", "en");
        AbsenceValidator.validate(landlord, absence(0, "2026-08-01", "2026-08-02"), Collections.emptyList());
    }

    @Test
    public void clipKeepsTheDaysInsideResidency() {
        Person shortened = mia.copy();
        shortened.moveOut = LocalDate.of(2026, 8, 7);
        Absence clipped = AbsenceValidator.clipToResidency(shortened, absence(5, "2026-08-01", "2026-08-14"));
        assertEquals(LocalDate.of(2026, 8, 7), clipped.toDate);
        assertEquals(5, clipped.id);
        assertNull(AbsenceValidator.clipToResidency(shortened, absence(6, "2026-09-01", "2026-09-05")));
    }
}
