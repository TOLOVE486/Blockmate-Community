package com.team24.blockmate.data.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.time.LocalDate;

/** Days a resident was away, registered by the resident. Inclusive; never overlaps the same person's other absences. */
@Entity(tableName = "absences", indices = {@Index("personId")})
public class Absence {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public long personId;
    public LocalDate fromDate;
    public LocalDate toDate;

    public static Absence of(long id, long personId, LocalDate fromDate, LocalDate toDate) {
        Absence a = new Absence();
        a.id = id;
        a.personId = personId;
        a.fromDate = fromDate;
        a.toDate = toDate;
        return a;
    }

    public boolean covers(LocalDate day) {
        return !day.isBefore(fromDate) && !day.isAfter(toDate);
    }

    public Absence copy() {
        return of(id, personId, fromDate, toDate);
    }
}
