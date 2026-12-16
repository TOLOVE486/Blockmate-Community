package com.team24.blockmate.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** One apartment. The demo seed uses the unit number as its id (unit "508" has id 508). */
@Entity(tableName = "units")
public class Unit {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public long buildingId;
    /** Display number, e.g. "508". */
    public String number;
    /** Floor, used by the building view and to sort listings by distance. */
    public int level;

    public static Unit of(long id, long buildingId, String number, int level) {
        Unit u = new Unit();
        u.id = id;
        u.buildingId = buildingId;
        u.number = number;
        u.level = level;
        return u;
    }

    public Unit copy() {
        return of(id, buildingId, number, level);
    }
}
