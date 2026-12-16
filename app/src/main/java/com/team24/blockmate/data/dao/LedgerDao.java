package com.team24.blockmate.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.team24.blockmate.data.entity.LedgerEntry;

import java.util.List;

/** Append-only on purpose: there is no @Update, and the only delete is the full demo reset. */
@Dao
public interface LedgerDao {

    @Insert
    void insertAll(List<LedgerEntry> entries);

    @Query("SELECT * FROM ledger_entries WHERE unitId = :unitId ORDER BY id")
    List<LedgerEntry> getForUnit(long unitId);

    @Query("SELECT * FROM ledger_entries WHERE billId = :billId ORDER BY id")
    List<LedgerEntry> getForBill(long billId);

    /** Only for "Reset demo data". Never call this from normal app flows. */
    @Query("DELETE FROM ledger_entries")
    void deleteAllForDemoReset();
}
