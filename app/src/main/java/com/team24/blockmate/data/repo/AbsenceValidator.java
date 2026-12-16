package com.team24.blockmate.data.repo;

import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.model.Role;

import java.time.LocalDate;
import java.util.List;

/** Data rules for absences (design doc section 3). */
public final class AbsenceValidator {

    private AbsenceValidator() {
    }

    /**
     * @param existing the person's other absences; an entry with the same id as {@code candidate} is ignored
     * @throws IllegalArgumentException with a message the UI can show
     */
    public static void validate(Person person, Absence candidate, List<Absence> existing) {
        if (person == null || person.role != Role.RESIDENT) {
            throw new IllegalArgumentException("Only residents can register an absence.");
        }
        if (candidate.personId != person.id) {
            throw new IllegalArgumentException("Absence belongs to a different person.");
        }
        if (candidate.fromDate == null || candidate.toDate == null) {
            throw new IllegalArgumentException("Choose both a start and an end date.");
        }
        if (candidate.toDate.isBefore(candidate.fromDate)) {
            throw new IllegalArgumentException("The end date is before the start date.");
        }
        if (!person.inResidencyOn(candidate.fromDate) || !person.inResidencyOn(candidate.toDate)) {
            throw new IllegalArgumentException("Absences must fall within your move-in and move-out dates.");
        }
        for (Absence other : existing) {
            if (other.id != candidate.id && overlaps(other, candidate)) {
                throw new IllegalArgumentException("This overlaps another absence you registered.");
            }
        }
    }

    /**
     * Fits an absence inside the person's residency after the landlord changes their dates.
     * Returns null if no day of it remains.
     */
    public static Absence clipToResidency(Person person, Absence absence) {
        LocalDate from = absence.fromDate;
        LocalDate to = absence.toDate;
        if (person.moveIn == null) {
            return null;
        }
        if (from.isBefore(person.moveIn)) {
            from = person.moveIn;
        }
        if (person.moveOut != null && to.isAfter(person.moveOut)) {
            to = person.moveOut;
        }
        if (to.isBefore(from)) {
            return null;
        }
        return Absence.of(absence.id, absence.personId, from, to);
    }

    private static boolean overlaps(Absence a, Absence b) {
        return !a.toDate.isBefore(b.fromDate) && !b.toDate.isBefore(a.fromDate);
    }
}
