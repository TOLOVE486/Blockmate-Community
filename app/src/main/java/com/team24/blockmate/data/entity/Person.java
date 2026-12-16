package com.team24.blockmate.data.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.team24.blockmate.model.Role;

import java.time.LocalDate;

/**
 * A resident or the landlord. Residency dates are entered by the landlord and are inclusive:
 * moveIn is the first night, moveOut the last night, null moveOut means still living there.
 * A person belongs to one unit only and keeps that unitId after moving out (needed for settlement).
 */
@Entity(tableName = "people", indices = {@Index("unitId")})
public class Person {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public String name;
    public Role role;
    /** Null for the landlord. */
    public Long unitId;
    public LocalDate moveIn;
    public LocalDate moveOut;
    /** Pays the unit's utility accounts by default. */
    public boolean accountHolder;
    /** Preferred UI language tag, e.g. "en" or "zh". */
    public String language;

    public static Person resident(long id, String name, long unitId, LocalDate moveIn, LocalDate moveOut,
                                  boolean accountHolder, String language) {
        Person p = new Person();
        p.id = id;
        p.name = name;
        p.role = Role.RESIDENT;
        p.unitId = unitId;
        p.moveIn = moveIn;
        p.moveOut = moveOut;
        p.accountHolder = accountHolder;
        p.language = language;
        return p;
    }

    public static Person landlord(long id, String name, String language) {
        Person p = new Person();
        p.id = id;
        p.name = name;
        p.role = Role.LANDLORD;
        p.language = language;
        return p;
    }

    /** True if the residency period covers the day (absences are not considered here). */
    public boolean inResidencyOn(LocalDate day) {
        return role == Role.RESIDENT
                && moveIn != null
                && !day.isBefore(moveIn)
                && (moveOut == null || !day.isAfter(moveOut));
    }

    public Person copy() {
        Person p = new Person();
        p.id = id;
        p.name = name;
        p.role = role;
        p.unitId = unitId;
        p.moveIn = moveIn;
        p.moveOut = moveOut;
        p.accountHolder = accountHolder;
        p.language = language;
        return p;
    }
}
