package com.team24.blockmate.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.team24.blockmate.data.entity.Building;
import com.team24.blockmate.data.entity.Unit;

import java.util.List;

@Dao
public interface BuildingDao {

    @Insert
    void insertBuilding(Building building);

    @Insert
    void insertUnits(List<Unit> units);

    @Query("SELECT * FROM buildings LIMIT 1")
    Building getBuilding();

    @Query("SELECT * FROM units ORDER BY level, number")
    List<Unit> getUnits();

    @Query("SELECT * FROM units WHERE id = :unitId")
    Unit getUnit(long unitId);

    @Query("DELETE FROM buildings")
    void deleteAllBuildings();

    @Query("DELETE FROM units")
    void deleteAllUnits();
}
