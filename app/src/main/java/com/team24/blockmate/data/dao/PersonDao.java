package com.team24.blockmate.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.Person;

import java.util.List;

@Dao
public interface PersonDao {

    @Insert
    void insertPeople(List<Person> people);

    @Update
    void updatePerson(Person person);

    @Query("SELECT * FROM people ORDER BY id")
    List<Person> getAll();

    @Query("SELECT * FROM people WHERE id = :personId")
    Person getById(long personId);

    /** Includes residents who have moved out: they stay in settlement until their balance is zero. */
    @Query("SELECT * FROM people WHERE unitId = :unitId AND role = 'RESIDENT' ORDER BY id")
    List<Person> getResidentsOfUnit(long unitId);

    @Query("SELECT * FROM people WHERE role = 'LANDLORD' ORDER BY id LIMIT 1")
    Person getLandlord();

    @Insert
    long insertAbsence(Absence absence);

    @Insert
    void insertAbsences(List<Absence> absences);

    @Update
    void updateAbsence(Absence absence);

    @Delete
    void deleteAbsence(Absence absence);

    @Query("SELECT a.* FROM absences a JOIN people p ON a.personId = p.id "
            + "WHERE p.unitId = :unitId ORDER BY a.fromDate, a.id")
    List<Absence> getAbsencesForUnit(long unitId);

    @Query("SELECT * FROM absences WHERE personId = :personId ORDER BY fromDate, id")
    List<Absence> getAbsencesForPerson(long personId);

    @Query("DELETE FROM people")
    void deleteAllPeople();

    @Query("DELETE FROM absences")
    void deleteAllAbsences();
}
