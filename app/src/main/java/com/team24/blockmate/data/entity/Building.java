package com.team24.blockmate.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** The single building the app serves. */
@Entity(tableName = "buildings")
public class Building {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public String name;
    /** Total floors including the ground-floor lobby (level 0 has no units). */
    public int floors;
    public int unitsPerFloor;

    public static Building of(long id, String name, int floors, int unitsPerFloor) {
        Building b = new Building();
        b.id = id;
        b.name = name;
        b.floors = floors;
        b.unitsPerFloor = unitsPerFloor;
        return b;
    }

    public Building copy() {
        return of(id, name, floors, unitsPerFloor);
    }
}
