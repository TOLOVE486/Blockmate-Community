package com.team24.blockmate.data.repo;

import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.model.UnitTimeline;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** {@link UnitTimeline} built from a unit's residents and their absences. Inputs are copied. */
public class ResidencyTimeline implements UnitTimeline {

    private final List<Person> residents = new ArrayList<>();
    private final List<Absence> absences = new ArrayList<>();

    public ResidencyTimeline(List<Person> residents, List<Absence> absences) {
        for (Person p : residents) {
            this.residents.add(p.copy());
        }
        for (Absence a : absences) {
            this.absences.add(a.copy());
        }
        this.residents.sort(Comparator.comparingLong(p -> p.id));
    }

    @Override
    public List<Long> inResidencyOn(LocalDate day) {
        List<Long> ids = new ArrayList<>();
        for (Person p : residents) {
            if (p.inResidencyOn(day)) {
                ids.add(p.id);
            }
        }
        return ids;
    }

    @Override
    public List<Long> presentOn(LocalDate day) {
        List<Long> ids = new ArrayList<>();
        for (Long id : inResidencyOn(day)) {
            if (!isAway(id, day)) {
                ids.add(id);
            }
        }
        return ids;
    }

    private boolean isAway(long personId, LocalDate day) {
        for (Absence a : absences) {
            if (a.personId == personId && a.covers(day)) {
                return true;
            }
        }
        return false;
    }
}
