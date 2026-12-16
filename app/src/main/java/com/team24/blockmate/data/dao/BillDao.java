package com.team24.blockmate.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;

import java.util.List;

@Dao
public interface BillDao {

    @Insert
    long insertBill(BillRecord bill);

    @Insert
    void insertBills(List<BillRecord> bills);

    @Insert
    void insertParticipants(List<BillParticipant> participants);

    /** Used to set or clear the waived flag; replaces the row with the same (billId, personId). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertParticipant(BillParticipant participant);

    @Query("SELECT * FROM bills WHERE unitId = :unitId ORDER BY periodStart DESC, id DESC")
    List<BillRecord> getBillsForUnit(long unitId);

    @Query("SELECT * FROM bills WHERE id = :billId")
    BillRecord getBill(long billId);

    @Query("SELECT * FROM bill_participants WHERE billId = :billId ORDER BY personId")
    List<BillParticipant> getParticipants(long billId);

    /** Status is passed as the enum name, e.g. "REVERSED". */
    @Query("UPDATE bills SET status = :status WHERE id = :billId")
    void updateStatus(long billId, String status);

    @Query("DELETE FROM bills")
    void deleteAllBills();

    @Query("DELETE FROM bill_participants")
    void deleteAllParticipants();
}
